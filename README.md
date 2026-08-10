# Kosh 💚

**Your money, one calm place.**

Kosh is a local-first personal finance app for Android. It tracks your accounts,
transactions, savings pots and subscriptions — and answers plain-English questions
about your own money with a built-in assistant called **Ask Kosh**.

Everything is computed **on your device**. No account, no cloud, no tracking, no data
sales. Your numbers never leave your phone.

> Kosh is an original app. It was inspired by the *idea* of AI-assisted personal
> finance (apps like Treasury.sh), but it is not a copy: its own design language,
> its own features, and its own code.

---

## ✨ Features

| | |
|---|---|
| 🏠 **Home dashboard** | Net worth at a glance with a trend sparkline, monthly income/expense/savings plan, savings pots, recent activity and recurring charges. |
| 🧾 **Activity** | Every transaction, searchable, filterable by category, grouped by day. |
| 🏺 **Pots & plan** | Savings pots (Trip to Italy, Emergency fund…) with progress, plus a monthly plan with income, expense and savings targets. |
| 🏦 **Net worth** | Assets vs liabilities, a 6-month trend chart, and accounts you can hide from the total. |
| 🔁 **Subscriptions** | Track recurring charges, their monthly & yearly totals, pause or remove them. |
| 🔎 **Insights** | Auto-generated, rule-based findings: top categories, possible double charges, savings rate, subscription totals and more. |
| 💬 **Ask Kosh** | A chat assistant that answers from *your* data — "How much did I spend on food this month?", "What's my net worth?", "Any double charges?" |
| 🧠 **Learns your categories** | Correct a category once and Kosh remembers the merchant keyword for next time. |
| 💱 **Multi-currency** | ₹, $, €, £ — Indian lakh/crore compact notation supported. |
| 📤 **CSV export** | Export every transaction to a file, anytime. |
| 🔒 **Private by design** | 100% offline. Works without internet, no permissions needed. |

## 🧰 Tech stack

- **Kotlin** + **Jetpack Compose** (Material 3), single-activity, MVVM
- **Room** for local persistence (accounts, transactions, budgets, subscriptions,
  learned category rules, monthly net worth snapshots, settings)
- **Navigation Compose**, **ViewModel + StateFlow**, custom Canvas charts
- Min SDK 26 · Target SDK 34 · No external analytics or network permissions

## 🚀 Build it yourself

You need JDK 17 and Android Studio (or the Android SDK + command line).

```bash
# In Android Studio: open this folder, let Gradle sync, press Run ▶
# Or from the command line:
./gradlew :app:assembleDebug
# APK → app/build/outputs/apk/debug/app-debug.apk
```

Install the APK on your phone by enabling *Install unknown apps* for your file
manager — no Play Store account needed.

## 🗺️ App map

```
Home        → Net worth hero · Ask Kosh · Monthly plan · Pots · Recent · On repeat
Activity    → Searchable, filterable transaction journal (+ add/edit/delete)
Pots & plan → Savings pots + monthly targets
Net worth   → Assets & liabilities + 6-month trend
More        → Subscriptions · Insights · Settings (name, currency, plan, CSV export, erase)
Ask Kosh    → Chat with your data (fully local, rule-based)
```

## 🔐 Privacy

Kosh holds **all data in a local Room database** on your device. The app requests
**no permissions** and has **no network code**. The only way data leaves the phone
is if *you* export it as a CSV file.

## ⚠️ Disclaimer

Kosh is a budgeting and tracking tool. It is **not financial advice** — it's
friendly math on your own numbers. For big financial decisions, talk to a licensed
professional.

---

Made with 💚 for people who like to know where their money goes.
