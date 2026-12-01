"""
Trains the built-in model used by the running application, on SYNTHETIC payments.

The data and model settings live in ../serving/training.py. The metrics only show that
the model learned the data generator, not real-world accuracy.

Usage (from ml-module):  python src/train_transaction_model.py
"""
import argparse
import json
import os
import sys

from sklearn.metrics import average_precision_score, precision_score, recall_score, roc_auc_score

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "serving"))
from training import fit, split_synthetic  # noqa: E402


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--model-out", default=os.path.join(HERE, "..", "serving", "model_txn.json"))
    args = parser.parse_args()

    x_train, x_test, y_train, y_test = split_synthetic()
    model = fit(x_train, y_train)

    p = model.predict_proba(x_test)[:, 1]
    metrics = {
        "data": "synthetic",
        "roc_auc": round(float(roc_auc_score(y_test, p)), 4),
        "pr_auc": round(float(average_precision_score(y_test, p)), 4),
        "precision_at_0.5": round(float(precision_score(y_test, p >= 0.5)), 4),
        "recall_at_0.5": round(float(recall_score(y_test, p >= 0.5)), 4),
        "recall_at_0.25": round(float(recall_score(y_test, p >= 0.25)), 4),
        "precision_at_0.25": round(float(precision_score(y_test, p >= 0.25)), 4),
    }
    model.save_model(args.model_out)
    print(json.dumps(metrics, indent=2))


if __name__ == "__main__":
    main()
