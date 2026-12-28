# Graph Report - src  (2026-12-28)

## Corpus Check
- Corpus is ~29,928 words - fits in a single context window. You may not need a graph.

## Summary
- 745 nodes · 2046 edges · 21 communities (12 shown, 9 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 78 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Kotlin Community 0
- Kotlin Community 1
- Kotlin Community 2
- Kotlin Community 3
- Kotlin Community 4
- Kotlin Community 5
- Kotlin Community 6
- Kotlin Community 7
- Kotlin Community 8
- Kotlin Community 9
- Kotlin Community 10
- Kotlin Community 11
- Kotlin Community 12
- Kotlin Community 13
- Kotlin Community 14
- Kotlin Community 15
- Kotlin Community 16
- Kotlin Community 17
- Kotlin Community 19

## God Nodes (most connected - your core abstractions)
1. `FinanceRepository` - 43 edges
2. `SpendlyticAppRoot()` - 38 edges
3. `TransactionViewModel` - 37 edges
4. `ApiResponse` - 35 edges
5. `SpendlyticApiService` - 35 edges
6. `SecureTokenStorage` - 25 edges
7. `AuthViewModel` - 25 edges
8. `ExpenseCategory` - 24 edges
9. `Expense` - 23 edges
10. `DashboardViewModel` - 23 edges

## Surprising Connections (you probably didn't know these)
- `TrendAreaChart()` --calls--> `EmptyStateBox()`  [INFERRED]
  main/java/com/spendlytic/mobile/ui/components/Charts.kt → main/java/com/spendlytic/mobile/ui/components/CommonComponents.kt
- `DashboardScreen()` --calls--> `TrendAreaChart()`  [INFERRED]
  main/java/com/spendlytic/mobile/ui/screens/dashboard/DashboardScreen.kt → main/java/com/spendlytic/mobile/ui/components/Charts.kt
- `TransactionFeatureScaffold()` --calls--> `TrendAreaChart()`  [INFERRED]
  main/java/com/spendlytic/mobile/ui/screens/transactions/TransactionScreen.kt → main/java/com/spendlytic/mobile/ui/components/Charts.kt
- `CashFlowGroupedChart()` --calls--> `EmptyStateBox()`  [INFERRED]
  main/java/com/spendlytic/mobile/ui/components/Charts.kt → main/java/com/spendlytic/mobile/ui/components/CommonComponents.kt
- `DashboardScreen()` --calls--> `CashFlowGroupedChart()`  [INFERRED]
  main/java/com/spendlytic/mobile/ui/screens/dashboard/DashboardScreen.kt → main/java/com/spendlytic/mobile/ui/components/Charts.kt

## Import Cycles
- None detected.

## Communities (21 total, 9 thin omitted)

### Community 0 - "Kotlin Community 0"
Cohesion: 0.06
Nodes (30): CurrencyFormatter, DateUtils, ConfirmDeleteDialog(), EmptyStateBox(), FeedbackBanner(), FilterPillButton(), MetricTile(), MonthYearFilterRow() (+22 more)

### Community 1 - "Kotlin Community 1"
Cohesion: 0.06
Nodes (45): DashboardCalculator, LocalFinancialAiEngine, Budget, BudgetAnalysis, BudgetStatus, NEAR_LIMIT, NOT_SET, OVER_BUDGET (+37 more)

### Community 2 - "Kotlin Community 2"
Cohesion: 0.08
Nodes (34): ApiResponse, SpendlyticApiService, AnalysisBudgetCategoryDto, AnalysisBudgetDto, AnalysisDatasetDto, AnalysisHistoryDto, AnalysisResultDto, AnalysisSavingDto (+26 more)

### Community 3 - "Kotlin Community 3"
Cohesion: 0.05
Nodes (13): AppContainer, CsvExporter, CacheCleaner, MainActivity, SpendlyticApplication, SpendlyticAppRoot(), ContactDialog(), PrivacyTermsDialog() (+5 more)

### Community 4 - "Kotlin Community 4"
Cohesion: 0.08
Nodes (4): SpendlyticDatabase, FinanceRepository, AnalysisViewModel, DashboardViewModel

### Community 5 - "Kotlin Community 5"
Cohesion: 0.09
Nodes (12): AnalysisHistoryDao, BudgetDao, ExpenseDao, IncomeDao, SavingDao, UserDao, AnalysisHistoryEntity, BudgetEntity (+4 more)

### Community 6 - "Kotlin Community 6"
Cohesion: 0.07
Nodes (10): FileSanitizer, DatedAmount, TrendChartCalculator, TimeFilter, DAILY, MONTHLY, WEEKLY, YEARLY (+2 more)

### Community 8 - "Kotlin Community 8"
Cohesion: 0.13
Nodes (6): ActualVsAiComparisonList(), CashFlowGroupedChart(), HorizontalMetricBar(), LegendDot(), TrendAreaChart(), SpendlyticTheme()

### Community 9 - "Kotlin Community 9"
Cohesion: 0.25
Nodes (3): AuthRepository, PendingOtp, User

### Community 11 - "Kotlin Community 11"
Cohesion: 0.26
Nodes (12): AnalysisCalculator, ComparisonRow, RecommendationSection, AnalysisDataset, AnalysisHistory, AnalysisResult, AnalysisResultBody(), AnalyzeScreen() (+4 more)

### Community 12 - "Kotlin Community 12"
Cohesion: 0.17
Nodes (3): PasswordRuleResult, PasswordValidator, AuthViewModel

### Community 17 - "Kotlin Community 17"
Cohesion: 0.15
Nodes (7): AppStrings, IncomeCategory, FREELANCE, GIFT, INVESTMENT, OTHER, SALARY

## Knowledge Gaps
- **28 isolated node(s):** `SALARY`, `FREELANCE`, `INVESTMENT`, `GIFT`, `OTHER` (+23 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 150 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **9 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `SecureTokenStorage` connect `Kotlin Community 13` to `Kotlin Community 3`, `Kotlin Community 4`, `Kotlin Community 7`, `Kotlin Community 9`, `Kotlin Community 14`, `Kotlin Community 15`, `Kotlin Community 16`?**
  _High betweenness centrality (0.214) - this node is a cross-community bridge._
- **Are the 9 inferred relationships involving `SpendlyticAppRoot()` (e.g. with `ChangePasswordScreen()` and `ForgotPasswordScreen()`) actually correct?**
  _`SpendlyticAppRoot()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **What connects `SALARY`, `FREELANCE`, `INVESTMENT` to the rest of the system?**
  _28 weakly-connected nodes found - possible missing edges._
- **Should `Kotlin Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.0552006552006552 - nodes in this community are weakly interconnected._
- **Why does `FinanceRepository` connect `Kotlin Community 4` to `Kotlin Community 1`, `Kotlin Community 3`, `Kotlin Community 6`, `Kotlin Community 7`, `Kotlin Community 9`, `Kotlin Community 11`, `Kotlin Community 12`, `Kotlin Community 13`, `Kotlin Community 18`?**
  _High betweenness centrality (0.185) - this node is a cross-community bridge._
- **Should `Kotlin Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.0559244126659857 - nodes in this community are weakly interconnected._
- **Why does `SpendlyticApiService` connect `Kotlin Community 2` to `Kotlin Community 16`?**
  _High betweenness centrality (0.148) - this node is a cross-community bridge._