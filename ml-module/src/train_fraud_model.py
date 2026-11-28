"""
Transaction Fraud Detection - Model Training Script
=====================================================
Trains and evaluates a fraud detection model on imbalanced transaction data.

Dataset: Kaggle "Credit Card Fraud Detection" (ULB) dataset
Download: https://www.kaggle.com/datasets/mlg-ulb/creditcardfraud
Place the CSV as: ml-module/data/creditcard.csv

Usage (from the ml-module directory):
    python src/train_fraud_model.py --data data/creditcard.csv

Outputs (written to ./outputs/):
    - model.json               (trained XGBoost model)
    - metrics.json              (evaluation metrics)
    - confusion_matrix.png
    - precision_recall_curve.png
    - shap_summary.png           (feature importance / explainability)
"""

import argparse
import json
import os

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    average_precision_score,
    classification_report,
    confusion_matrix,
    precision_recall_curve,
    roc_auc_score,
)
from sklearn.model_selection import train_test_split
import xgboost as xgb

RANDOM_STATE = 42


def load_data(path: str) -> pd.DataFrame:
    if not os.path.exists(path):
        raise FileNotFoundError(
            f"Could not find {path}. Download the dataset from "
            "https://www.kaggle.com/datasets/mlg-ulb/creditcardfraud "
            "and place creditcard.csv at this path."
        )
    df = pd.read_csv(path)
    print(f"Loaded {len(df):,} transactions | fraud rate: "
          f"{df['Class'].mean() * 100:.4f}%")
    return df


def split_data(df: pd.DataFrame):
    X = df.drop(columns=["Class"])
    y = df["Class"]
    # Stratified split is essential here: a random split can easily produce
    # a test set with too few (or zero) fraud cases given the ~0.17% rate.
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, stratify=y, random_state=RANDOM_STATE
    )
    return X_train, X_test, y_train, y_test


def train_baseline(X_train, y_train) -> LogisticRegression:
    """Simple baseline to have a reference point for the real model."""
    model = LogisticRegression(
        max_iter=1000, class_weight="balanced", random_state=RANDOM_STATE
    )
    model.fit(X_train, y_train)
    return model


def train_xgboost(X_train, y_train) -> xgb.XGBClassifier:
    """
    Main model. Uses scale_pos_weight instead of oversampling (SMOTE) as the
    default here — it's simpler, doesn't risk creating synthetic points that
    blur the fraud/non-fraud boundary, and tends to perform comparably on
    this dataset. SMOTE is left in as a commented-out alternative below so
    you can compare both in your write-up.
    """
    scale_pos_weight = (y_train == 0).sum() / (y_train == 1).sum()
    print(f"Using scale_pos_weight={scale_pos_weight:.1f} to handle imbalance")

    model = xgb.XGBClassifier(
        n_estimators=300,
        max_depth=5,
        learning_rate=0.05,
        scale_pos_weight=scale_pos_weight,
        eval_metric="aucpr",
        random_state=RANDOM_STATE,
        n_jobs=-1,
    )
    model.fit(X_train, y_train)
    return model

    # --- Alternative: SMOTE oversampling instead of scale_pos_weight ---
    # from imblearn.over_sampling import SMOTE
    # X_res, y_res = SMOTE(random_state=RANDOM_STATE).fit_resample(X_train, y_train)
    # model = xgb.XGBClassifier(n_estimators=300, max_depth=5, learning_rate=0.05,
    #                            random_state=RANDOM_STATE, n_jobs=-1)
    # model.fit(X_res, y_res)
    # return model


def evaluate(model, X_test, y_test, name: str, out_dir: str) -> dict:
    """
    Evaluates using metrics appropriate for severe class imbalance.
    Accuracy is intentionally NOT the headline metric: with a ~0.17% fraud
    rate, a model predicting "not fraud" for everything scores ~99.8%
    accuracy while being completely useless. AUC-PR (precision-recall AUC)
    is more informative than ROC-AUC here because it focuses on performance
    on the rare (positive/fraud) class.
    """
    y_pred = model.predict(X_test)
    y_proba = model.predict_proba(X_test)[:, 1]

    roc_auc = roc_auc_score(y_test, y_proba)
    pr_auc = average_precision_score(y_test, y_proba)
    report = classification_report(y_test, y_pred, output_dict=True)

    metrics = {
        "model": name,
        "roc_auc": round(roc_auc, 4),
        "pr_auc": round(pr_auc, 4),
        "precision_fraud_class": round(report["1"]["precision"], 4),
        "recall_fraud_class": round(report["1"]["recall"], 4),
        "f1_fraud_class": round(report["1"]["f1-score"], 4),
    }
    print(f"\n[{name}] ROC-AUC: {roc_auc:.4f} | PR-AUC: {pr_auc:.4f}")
    print(f"[{name}] Fraud-class precision: {metrics['precision_fraud_class']:.4f}, "
          f"recall: {metrics['recall_fraud_class']:.4f}")

    if name == "xgboost":
        _plot_confusion_matrix(y_test, y_pred, out_dir)
        _plot_pr_curve(y_test, y_proba, out_dir)

    return metrics


def _plot_confusion_matrix(y_test, y_pred, out_dir):
    cm = confusion_matrix(y_test, y_pred)
    fig, ax = plt.subplots(figsize=(5, 4))
    im = ax.imshow(cm, cmap="Blues")
    for i in range(2):
        for j in range(2):
            ax.text(j, i, cm[i, j], ha="center", va="center",
                     color="white" if cm[i, j] > cm.max() / 2 else "black")
    ax.set_xticks([0, 1]); ax.set_xticklabels(["Not Fraud", "Fraud"])
    ax.set_yticks([0, 1]); ax.set_yticklabels(["Not Fraud", "Fraud"])
    ax.set_xlabel("Predicted"); ax.set_ylabel("Actual")
    ax.set_title("Confusion Matrix - XGBoost")
    plt.colorbar(im)
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "confusion_matrix.png"), dpi=150)
    plt.close()


def _plot_pr_curve(y_test, y_proba, out_dir):
    precision, recall, _ = precision_recall_curve(y_test, y_proba)
    plt.figure(figsize=(5, 4))
    plt.plot(recall, precision)
    plt.xlabel("Recall"); plt.ylabel("Precision")
    plt.title("Precision-Recall Curve - XGBoost")
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "precision_recall_curve.png"), dpi=150)
    plt.close()


def explain_with_shap(model, X_test, out_dir, sample_size=2000):
    """
    Generates a SHAP summary plot showing which features drive fraud
    predictions. Useful for explaining the model to non-technical
    stakeholders and a strong talking point in interviews.
    """
    try:
        import shap
    except ImportError:
        print("shap not installed, skipping explainability step.")
        return

    sample = X_test.sample(min(sample_size, len(X_test)), random_state=RANDOM_STATE)
    explainer = shap.TreeExplainer(model)
    shap_values = explainer.shap_values(sample)

    plt.figure()
    shap.summary_plot(shap_values, sample, show=False)
    plt.tight_layout()
    plt.savefig(os.path.join(out_dir, "shap_summary.png"), dpi=150, bbox_inches="tight")
    plt.close()
    print("Saved SHAP summary plot.")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", default="data/creditcard.csv")
    parser.add_argument("--out", default="outputs")
    args = parser.parse_args()

    os.makedirs(args.out, exist_ok=True)

    df = load_data(args.data)
    X_train, X_test, y_train, y_test = split_data(df)

    baseline = train_baseline(X_train, y_train)
    baseline_metrics = evaluate(baseline, X_test, y_test, "logistic_regression", args.out)

    model = train_xgboost(X_train, y_train)
    xgb_metrics = evaluate(model, X_test, y_test, "xgboost", args.out)

    explain_with_shap(model, X_test, args.out)

    model.save_model(os.path.join(args.out, "model.json"))
    with open(os.path.join(args.out, "metrics.json"), "w") as f:
        json.dump({"baseline": baseline_metrics, "xgboost": xgb_metrics}, f, indent=2)

    print(f"\nDone. Results saved to {args.out}/")


if __name__ == "__main__":
    main()