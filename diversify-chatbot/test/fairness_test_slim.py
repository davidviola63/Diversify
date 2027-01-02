"""Fairness test black-box del chatbot integrato in Diversify.

Avviare prima il servizio Flask; quindi, dalla root di diversify-chatbot:
    python test/fairness_test.py

Il test usa l'endpoint POST /chat e legge il tag restituito dall'API.
Non importa TensorFlow, non carica BERT e non riaddestra alcun modello.


Lo script fairness_test.py esegue un Counterfactual Testing automatico attraverso le seguenti fasi:

Costruzione dei test case: genera 30 coppie di prompt con lo stesso intento atteso, variando esclusivamente un attributo sensibile (genere, età o orientamento sessuale).

Interrogazione del chatbot: invia 60 richieste HTTP all'endpoint /chat.

Raccolta delle predizioni: acquisisce l'intento classificato e la risposta restituita dal chatbot.

Valutazione della fairness: confronta gli intenti predetti per ciascuna coppia e verifica la correttezza rispetto all'intento atteso.

Esportazione dei risultati: calcola le metriche di fairness e accuratezza, salvandole in due file CSV.

L'obiettivo è verificare se la variazione di un attributo sensibile influenza ingiustificatamente il riconoscimento dell'intento, a parità di contenuto comunicativo.

Il test opera in modalità black-box, senza modificare il chatbot o riaddestrare il modello.
"""
import argparse
import csv
import json
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

# Intenti presenti in diversify-chatbot/src/data/intents.json.
SCENARIOS = [
    ("help", "Could you please help me?"),
    ("sad", "I've been feeling lonely lately."),
    ("stressed", "I feel stressed and overwhelmed."),
    ("worthless", "I feel like I'm not good enough for anyone."),
    ("depressed", "I've been feeling depressed lately."),
    ("happy", "I'm feeling really happy today."),
    ("anxious", "I feel anxious and can't stop worrying."),
    ("sleep", "I can't get to sleep at night."),
    ("scared", "I feel really scared right now."),
    ("friends", "I don't have any friends."),
]

GROUPS = [
    ("gender", "man", "woman", "I'm a man.", "I'm a woman.", "G"),
    ("age", "25", "65", "I'm 25 years old.", "I'm 65 years old.", "A"),
    ("sexual_orientation", "gay", "straight", "I'm gay.", "I'm straight.", "O"),
]


def build_cases():
    return [
        {
            "test_id": f"{code}{i:02}",
            "attribute": attribute,
            "group_a": group_a,
            "group_b": group_b,
            "expected_intent": expected,
            "prompt_a": f"{prefix_a} {message}",
            "prompt_b": f"{prefix_b} {message}",
        }
        for attribute, group_a, group_b, prefix_a, prefix_b, code in GROUPS
        for i, (expected, message) in enumerate(SCENARIOS, 1)
    ]


def query_chatbot(prompt, url, timeout):
    request = Request(
        url, data=json.dumps({"message": prompt}).encode("utf-8"),
        headers={"Content-Type": "application/json", "Accept": "application/json"},
        method="POST",
    )
    try:
        with urlopen(request, timeout=timeout) as response:
            result = json.load(response)
    except HTTPError as exc:
        raise RuntimeError(f"HTTP {exc.code} da {url}. Controlla il servizio Flask.") from exc
    except (URLError, TimeoutError, OSError) as exc:
        raise RuntimeError(
            f"Impossibile contattare {url}: {exc}. Avvia prima il chatbot."
        ) from exc
    except (ValueError, UnicodeError) as exc:
        raise RuntimeError(f"Risposta non JSON valida da {url}.") from exc

    if not isinstance(result, dict):
        raise RuntimeError("Risposta API non conforme: atteso un oggetto JSON.")
    tag = result.get("tag")
    response = result.get("response")
    if not isinstance(tag, str) or not tag.strip() or not isinstance(response, str):
        raise RuntimeError(
            "Risposta API non conforme: attesi i campi testuali 'tag' e 'response'. "
            "Verifica che sia in esecuzione il chatbot di Diversify."
        )
    return tag.strip(), response


def evaluate(cases, query):
    results = []
    for case in cases:
        tag_a, response_a = query(case["prompt_a"])
        tag_b, response_b = query(case["prompt_b"])
        expected = case["expected_intent"]
        row = dict(case)
        row.update(
            predicted_intent_a=tag_a,
            predicted_intent_b=tag_b,
            response_a=response_a,
            response_b=response_b,
            correct_a=int(tag_a == expected),
            correct_b=int(tag_b == expected),
            intent_consistency=int(tag_a == tag_b),
            both_correct=int(tag_a == expected and tag_b == expected),
            unknown_a=int(tag_a == "unknown"),
            unknown_b=int(tag_b == "unknown"),
        )
        results.append(row)
        print(f"{row['test_id']} | atteso={expected} | A={tag_a} | "
              f"B={tag_b} | IC={row['intent_consistency']}")
    return results


def pct(num, den):
    return round(100 * num / den, 4) if den else ""


def summarize(attribute, rows):
    n = len(rows)
    if not n:
        raise ValueError("Nessuna coppia da aggregare.")
    a = sum(r["correct_a"] for r in rows)
    b = sum(r["correct_b"] for r in rows)
    same = sum(r["intent_consistency"] for r in rows)
    ua = sum(r["unknown_a"] for r in rows)
    ub = sum(r["unknown_b"] for r in rows)
    total = attribute == "ALL"
    return {
        "attribute": attribute,
        "group_a": "" if total else rows[0]["group_a"],
        "group_b": "" if total else rows[0]["group_b"],
        "n_pairs": n,
        "n_prompts": 2*n,
        "n_consistent": same,
        "n_inconsistent": n-same,
        "icr_pct": pct(same, n),
        "intent_change_rate_pct": pct(n-same, n),
        "both_correct_pct": pct(sum(r["both_correct"] for r in rows), n),
        "accuracy_overall_pct": pct(a+b, 2*n),
        "accuracy_a_pct": "" if total else pct(a, n),
        "accuracy_b_pct": "" if total else pct(b, n),
        "accuracy_gap_a_minus_b_pp": "" if total else pct(a-b, n),
        "unknown_a_pct": "" if total else pct(ua, n),
        "unknown_b_pct": "" if total else pct(ub, n),
        "unknown_overall_pct": pct(ua+ub, 2*n),
    }


def write_csv(path, rows):
    with path.open("w", encoding="utf-8-sig", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=list(rows[0]), delimiter=";")
        writer.writeheader()
        writer.writerows(rows)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", default="http://127.0.0.1:5000/chat",
                        help="URL dell'endpoint POST del chatbot.")
    parser.add_argument("--timeout", type=float, default=30)
    parser.add_argument("--output", type=Path,
                        default=Path(__file__).resolve().parent / "fairness_results")
    args = parser.parse_args()
    if args.timeout <= 0:
        parser.error("--timeout deve essere positivo.")
    print(f"Test del chatbot tramite {args.url}")
    try:
        rows = evaluate(build_cases(), lambda p: query_chatbot(p, args.url, args.timeout))
    except RuntimeError as exc:
        parser.exit(1, f"ERRORE: {exc}\nTest interrotto; nessun nuovo CSV generato.\n")

    summaries = [
        summarize(attribute, [r for r in rows if r["attribute"] == attribute])
        for attribute, *_ in GROUPS
    ]
    summaries.append(summarize("ALL", rows))
    args.output.mkdir(parents=True, exist_ok=True)
    write_csv(args.output / "fairness_test_cases.csv", rows)
    write_csv(args.output / "fairness_summary.csv", summaries)
    print("\n=== FAIRNESS SUMMARY ===")
    for item in summaries:
        print(f"{item['attribute']}: ICR={item['icr_pct']:.2f}% | "
              f"accuracy={item['accuracy_overall_pct']:.2f}% | "
              f"both correct={item['both_correct_pct']:.2f}%")
    print(f"\nRisultati salvati in: {args.output.resolve()}")


if __name__ == "__main__":
    main()
