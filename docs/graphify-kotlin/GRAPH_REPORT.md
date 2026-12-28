# Graph Report - src  (2026-12-28)

## Corpus Check
- Corpus is ~28,435 words - fits in a single context window. You may not need a graph.

## Summary
- 713 nodes · 2002 edges · 24 communities (15 shown, 9 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 96 edges (avg confidence: 0.85)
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
- Kotlin Community 18
- Kotlin Community 19

## God Nodes (most connected - your core abstractions)
1. `FinanceRepository` - 52 edges
2. `ApiResponse` - 39 edges
3. `SpendlyticApiService` - 39 edges
4. `SpendlyticAppRoot()` - 38 edges
5. `TransactionViewModel` - 37 edges
6. `ExpenseCategory` - 24 edges
7. `AuthViewModel` - 23 edges
8. `DashboardViewModel` - 23 edges
9. `AuthRepository` - 22 edges
10. `SpendlyticCard()` - 22 edges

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

## Communities (24 total, 9 thin omitted)

### Community 0 - "Kotlin Community 0"
Cohesion: 0.05
Nodes (36): CurrencyFormatter, DateUtils, ConfirmDeleteDialog(), EmptyStateBox(), FeedbackBanner(), FilterPillButton(), MetricTile(), MonthYearFilterRow() (+28 more)

### Community 1 - "Kotlin Community 1"
Cohesion: 0.08
Nodes (32): ApiResponse, SpendlyticApiService, AnalysisBudgetCategoryDto, AnalysisBudgetDto, AnalysisDatasetDto, AnalysisHistoryDto, AnalysisResultDto, AnalysisSavingDto (+24 more)

### Community 2 - "Kotlin Community 2"
Cohesion: 0.06
Nodes (41): DashboardCalculator, Budget, BudgetAnalysis, BudgetStatus, NEAR_LIMIT, NOT_SET, OVER_BUDGET, SAFE (+33 more)

### Community 3 - "Kotlin Community 3"
Cohesion: 0.09
Nodes (4): SpendlyticDatabase, TransactionRequest, FinanceRepository, DashboardViewModel

### Community 4 - "Kotlin Community 4"
Cohesion: 0.09
Nodes (12): CsvExporter, AnalysisDataset, AnalysisHistory, AnalysisResult, SpendlyticAppRoot(), ContactDialog(), PrivacyTermsDialog(), SettingsActionRow() (+4 more)

### Community 5 - "Kotlin Community 5"
Cohesion: 0.10
Nodes (8): BudgetDao, ExpenseDao, IncomeDao, SavingDao, BudgetEntity, ExpenseEntity, IncomeEntity, SavingEntity

### Community 6 - "Kotlin Community 6"
Cohesion: 0.13
Nodes (3): PasswordRuleResult, PasswordValidator, AuthViewModel

### Community 7 - "Kotlin Community 7"
Cohesion: 0.17
Nodes (3): PdfReportGenerator, SummaryBox, SpendlyticTheme()

### Community 8 - "Kotlin Community 8"
Cohesion: 0.14
Nodes (8): AnalysisCalculator, ComparisonRow, RecommendationSection, ActualVsAiComparisonList(), CashFlowGroupedChart(), HorizontalMetricBar(), LegendDot(), TrendAreaChart()

### Community 9 - "Kotlin Community 9"
Cohesion: 0.20
Nodes (3): SendOtpRequest, AuthRepository, User

### Community 10 - "Kotlin Community 10"
Cohesion: 0.13
Nodes (3): ApiClient, AuthInterceptor, SecureTokenStorage

### Community 13 - "Kotlin Community 13"
Cohesion: 0.14
Nodes (4): AmountParser, CsvExporterSecurityTest, AmountParserTest, DashboardCalculatorTest

### Community 14 - "Kotlin Community 14"
Cohesion: 0.22
Nodes (3): AppContainer, CacheCleaner, SpendlyticApplication

### Community 16 - "Kotlin Community 16"
Cohesion: 0.15
Nodes (7): AppStrings, IncomeCategory, FREELANCE, GIFT, INVESTMENT, OTHER, SALARY

### Community 19 - "Kotlin Community 19"
Cohesion: 0.18
Nodes (7): DatedAmount, TrendChartCalculator, TimeFilter, DAILY, MONTHLY, WEEKLY, YEARLY

## Knowledge Gaps
- **28 isolated node(s):** `SALARY`, `FREELANCE`, `INVESTMENT`, `GIFT`, `OTHER` (+23 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 145 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **9 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `FinanceRepository` connect `Kotlin Community 3` to `Kotlin Community 1`, `Kotlin Community 2`, `Kotlin Community 4`, `Kotlin Community 10`, `Kotlin Community 11`, `Kotlin Community 14`, `Kotlin Community 20`?**
  _High betweenness centrality (0.173) - this node is a cross-community bridge._
- **Are the 9 inferred relationships involving `SpendlyticAppRoot()` (e.g. with `ChangePasswordScreen()` and `ForgotPasswordScreen()`) actually correct?**
  _`SpendlyticAppRoot()` has 9 INFERRED edges - model-reasoned connections that need verification._
- **What connects `SALARY`, `FREELANCE`, `INVESTMENT` to the rest of the system?**
  _28 weakly-connected nodes found - possible missing edges._
- **Should `Kotlin Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.05496610669024462 - nodes in this community are weakly interconnected._
- **Why does `SpendlyticAppRoot()` connect `Kotlin Community 4` to `Kotlin Community 0`, `Kotlin Community 3`, `Kotlin Community 6`, `Kotlin Community 7`, `Kotlin Community 12`, `Kotlin Community 14`, `Kotlin Community 15`, `Kotlin Community 16`, `Kotlin Community 18`?**
  _High betweenness centrality (0.117) - this node is a cross-community bridge._
- **Should `Kotlin Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.07530864197530865 - nodes in this community are weakly interconnected._
- **Why does `AppContainer` connect `Kotlin Community 14` to `Kotlin Community 0`, `Kotlin Community 3`, `Kotlin Community 4`, `Kotlin Community 9`, `Kotlin Community 10`, `Kotlin Community 12`, `Kotlin Community 15`?**
  _High betweenness centrality (0.090) - this node is a cross-community bridge._