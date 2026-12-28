# Graph Report - Spendlytic  (2026-12-28)

## Corpus Check
- 199 files · ~78,291 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 22 file(s) not represented in the graph (top: (none) 13, .example 4, .pb 1)

## Summary
- 1023 nodes · 2915 edges · 37 communities (26 shown, 11 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 64 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Community 0
- Community 1
- Community 2
- Community 3
- Community 4
- Community 5
- Community 6
- Community 7
- Community 8
- Community 9
- Community 10
- Community 11
- Community 12
- Community 13
- Community 14
- Community 15
- Community 16
- Community 17
- Community 18
- Community 19
- Community 20
- Community 21
- Community 22
- Community 23
- Community 24
- Community 25
- Community 26
- Community 27

## God Nodes (most connected - your core abstractions)
1. `useLocale()` - 51 edges
2. `react` - 46 edges
3. `formatCurrency()` - 42 edges
4. `successResponse()` - 33 edges
5. `prop-types` - 32 edges
6. `react-icons` - 30 edges
7. `parseApiResponse()` - 27 edges
8. `SavingsFeaturePage()` - 25 edges
9. `framer-motion` - 23 edges
10. `react-router-dom` - 23 edges

## Surprising Connections (you probably didn't know these)
- `buildReadableInsight()` --calls--> `formatCurrency()`  [EXTRACTED]
  Frontend/src/features/dashboard/components/analyze-modal/analysisCalculations.js → Frontend/src/shared/utils/currency.js
- `NotFoundError` --inherits--> `ClientError`  [EXTRACTED]
  Backend/src/exceptions/NotFoundError.js → Backend/src/exceptions/ClientError.js
- `analyzeMonthlyFinanceHandler()` --calls--> `analyzeMonthlyFinance()`  [EXTRACTED]
  Backend/src/services/analysis/controllers/analysis-controller.js → Backend/src/services/analysis/services/analysis-service.js
- `getAnalysisHistoriesHandler()` --calls--> `getAnalysisHistories()`  [EXTRACTED]
  Backend/src/services/analysis/controllers/analysis-controller.js → Backend/src/services/analysis/services/analysis-service.js
- `saveAnalysisHistoryHandler()` --calls--> `saveAnalysisHistory()`  [EXTRACTED]
  Backend/src/services/analysis/controllers/analysis-controller.js → Backend/src/services/analysis/services/analysis-service.js

## Import Cycles
- None detected.

## Communities (37 total, 11 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.06
Nodes (73): App(), AppContent(), ScrollToHash(), LoginForm(), OtpBoxInput(), PasswordRuleChecklist(), RuleIcon(), RegisterMultiStep() (+65 more)

### Community 1 - "Community 1"
Cohesion: 0.08
Nodes (64): AuthProvider(), initAuth(), onLoginSuccess(), onLogout(), changePasswordApi(), forgotPasswordApi(), getUserLogged(), login() (+56 more)

### Community 2 - "Community 2"
Cohesion: 0.06
Nodes (62): AuthenticationError, ClientError, changePasswordHandler(), forgotPasswordHandler(), getMeHandler(), githubOAuthCallbackHandler, googleOAuthCallbackHandler, loginHandler() (+54 more)

### Community 3 - "Community 3"
Cohesion: 0.07
Nodes (48): verifyToken(), errorHandler(), app, corsOrigins, analyzeMonthlyFinanceHandler(), deleteAnalysisHistoryHandler(), getAnalysisHistoriesHandler(), saveAnalysisHistoryHandler() (+40 more)

### Community 4 - "Community 4"
Cohesion: 0.08
Nodes (49): BudgetCard(), BudgetFeaturePage(), budgetShape, buildCategoryBudgetSummary(), Field(), getExactBudgetForCategory(), getInitialBudgetDate(), Metric() (+41 more)

### Community 5 - "Community 5"
Cohesion: 0.07
Nodes (21): build_prompt(), GenAiInput, generate_insight(), normalize_language(), root(), BudgetInput, build_model_input(), build_recommendations() (+13 more)

### Community 6 - "Community 6"
Cohesion: 0.06
Nodes (44): author, dependencies, framer-motion@^12.38.0, jspdf@^4.2.1, prop-types@^15.8.1, react@^19.2.5, react-dom@^19.2.5, react-icons@^5.6.0 (+36 more)

### Community 7 - "Community 7"
Cohesion: 0.11
Nodes (45): buildAnalysisDataset(), buildBudgetAnalysis(), buildCashFlowChart(), buildDailyChartData(), buildDashboardData(), buildDateRangeChartData(), buildEarningOverviewChart(), buildEmptyMonthlyChartData() (+37 more)

### Community 8 - "Community 8"
Cohesion: 0.15
Nodes (37): buildReportParams(), DashboardReportPanel(), DEFAULT_REPORT_PERIOD, formatDateRangeLabel(), getReportPeriodLabel(), MONTH_SHORT_LABELS, ReportCard(), buildReportParams() (+29 more)

### Community 9 - "Community 9"
Cohesion: 0.07
Nodes (35): author, dependencies, bcrypt@^6.0.0, cors@^2.8.6, dotenv@^17.4.2, express@^5.2.1, jsonwebtoken@^9.0.3, multer@^2.1.1 (+27 more)

### Community 10 - "Community 10"
Cohesion: 0.13
Nodes (33): BUDGET_CATEGORIES, calculateBudgetStatus(), calculateProgress(), CATEGORY_LABELS, filterByPeriod(), normalizeExpenseCategory(), normalizeMonth(), recordMatchesPeriod() (+25 more)

### Community 11 - "Community 11"
Cohesion: 0.11
Nodes (22): DropdownMenu(), DropdownMenuItem(), DropdownMenuSeparator(), DropdownTriggerButton(), selectClasses, AnalyzeSelect(), DashboardCardFilterSelect(), getDashboardFilterOptions() (+14 more)

### Community 12 - "Community 12"
Cohesion: 0.18
Nodes (30): buildAnalysisCsvRows(), downloadAnalysisCsv(), downloadAnalysisPdf(), drawCard(), drawComparisonChart(), drawDataTable(), drawFooters(), drawHeader() (+22 more)

### Community 13 - "Community 13"
Cohesion: 0.13
Nodes (22): pool, NotFoundError, deleteAnalysisHistory(), deleteAnalysisHistory(), deleteBudget(), updateBudget(), deleteBudget(), deleteExpense() (+14 more)

### Community 14 - "Community 14"
Cohesion: 0.19
Nodes (18): useTheme(), ExpenseFeaturePage(), IncomeFeaturePage(), MetricCard(), TransactionDeleteModal(), TransactionFilterBar(), CategoryDropdown(), categoryOptionPropType (+10 more)

### Community 15 - "Community 15"
Cohesion: 0.16
Nodes (19): buildReadableInsight(), formatAiRecommendationText(), formatHistoryDate(), getDatasetGroups(), AnalysisResultPanel(), analyzeTabClasses, buttonClasses, chartClasses (+11 more)

### Community 16 - "Community 16"
Cohesion: 0.19
Nodes (23): AuthFeatureMockup(), DashboardMockup(), ExpenseMockup(), FeatureShell(), IncomeMockup(), MetricCard(), SpendingCategory(), TransactionChart() (+15 more)

### Community 17 - "Community 17"
Cohesion: 0.15
Nodes (26): addAnalysisHistory(), getAnalysisHistoriesByOwner(), analyzeMonthlyFinance(), buildActualPercentage(), buildFinanceModelPayload(), buildMonthlyDataset(), buildRecommendations(), buildSavingAnalysis() (+18 more)

### Community 18 - "Community 18"
Cohesion: 0.16
Nodes (25): buildCalendarDays(), CalendarDayButton(), clamp(), DashboardCalendar(), DashboardDatePickerField(), DashboardPeriodFilterButton(), updateMeasuredPanelPosition(), EndDaySlider() (+17 more)

### Community 19 - "Community 19"
Cohesion: 0.17
Nodes (22): ALLOWED_EXPENSE_CATEGORIES, buildReceiptNote(), CATEGORY_ALIASES, extractReceiptDate(), extractReceiptItems(), formatDateParts(), formatRupiah(), getFastApiErrorMessage() (+14 more)

### Community 20 - "Community 20"
Cohesion: 0.22
Nodes (19): CashFlowRangeFilter(), EndDaySlider(), getCashFlowRangeLabel(), getDaysInMonth(), getInitialPanelPosition(), getMonthLabel(), getPanelLeft(), getPanelPosition() (+11 more)

### Community 21 - "Community 21"
Cohesion: 0.26
Nodes (10): HeroDashboardBackdrop(), HeroSection(), MorphingText(), CashFlowCard(), formatDateRangeLabel(), getCashFlowSubtitle(), getLegacyPeriod(), handleLegacyPeriodChange() (+2 more)

### Community 22 - "Community 22"
Cohesion: 0.26
Nodes (10): LoadingIndicator(), DashboardFeaturePage(), getFirstName(), getGreeting(), getRecentBudgets(), getRecentSavings(), InsightPanel(), NetBalanceCard() (+2 more)

### Community 23 - "Community 23"
Cohesion: 0.27
Nodes (10): addExpense(), getExpensesByOwner(), addExpense(), CATEGORY_ALIASES, getExpensesByOwner(), normalizeAmount(), normalizeCategory(), normalizeDate() (+2 more)

### Community 24 - "Community 24"
Cohesion: 0.33
Nodes (9): ActualVsAiComparison(), CategoryComparisonCard(), ComparisonSummaryCard(), EXPENSE_AMOUNT_KEYS, MiniComparisonBar(), buildComparisonRows(), getCategoryExplanation(), categoryStatusClassName() (+1 more)

### Community 25 - "Community 25"
Cohesion: 0.36
Nodes (8): addSaving(), getSavingsByOwner(), addSaving(), buildSavingSummary(), getSavings(), getSavingSummary(), normalizeAmount(), updateSaving()

## Knowledge Gaps
- **11 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `react` connect `Community 0` to `Community 1`, `Community 4`, `Community 6`, `Community 8`, `Community 11`, `Community 14`, `Community 15`, `Community 16`, `Community 18`, `Community 20`, `Community 21`?**
  _High betweenness centrality (0.133) - this node is a cross-community bridge._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.06303369042074213 - nodes in this community are weakly interconnected._
- **Why does `formatCurrency()` connect `Community 16` to `Community 4`, `Community 8`, `Community 11`, `Community 12`, `Community 14`, `Community 15`, `Community 21`, `Community 22`, `Community 24`?**
  _High betweenness centrality (0.094) - this node is a cross-community bridge._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.07784810126582278 - nodes in this community are weakly interconnected._
- **Why does `validatePasswordRules()` connect `Community 0` to `Community 11`?**
  _High betweenness centrality (0.082) - this node is a cross-community bridge._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.061668289516390785 - nodes in this community are weakly interconnected._
- **Should `Community 3` be split into smaller, more focused modules?**
  _Cohesion score 0.07372229760289462 - nodes in this community are weakly interconnected._