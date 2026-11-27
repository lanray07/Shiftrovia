# Calculation and snapshot test evidence

Only executed JUnit results are listed. Device instrumentation is separate and has not been passed.

## com.shiftrovia.core.PayrollTest

Tests: 59; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| unpaidOverridesOverlappingPaidBreak | PASS |
| partialMinutesNotRoundedPrematurely | PASS |
| negativeRateRejected | PASS |
| effectiveRatePreservesPast | PASS |
| requiredSeventyPoundDifference | PASS |
| bonusIsNotAssumedExpected | PASS |
| unpaidBreak | PASS |
| knownAllowanceSurvivesMissingRate | PASS |
| weeklyThresholdIncludesWorkBeforePeriodStart | PASS |
| springForwardContractual | PASS |
| endAtMidnightBelongsToPriorDay | PASS |
| offsettingComponentsStillRequireReview | PASS |
| weeklyOvertimeUsesPriorDays | PASS |
| springForwardElapsed | PASS |
| allowanceCanExcludeOvertime | PASS |
| autumnElapsed | PASS |
| additionalOvertimeNotDoubleCounted | PASS |
| missingRateIsIncomplete | PASS |
| weeklyContextMustBeConfirmed | PASS |
| wrongCurrencyBlocked | PASS |
| scheduledIsNotWorked | PASS |
| aboveEstimateIsNegativeDifference | PASS |
| unconfirmedSlipIsNotTrusted | PASS |
| invalidBreakRejected | PASS |
| wrongPeriodBlocked | PASS |
| negativeAdjustmentsAllowed | PASS |
| jpyPrecision | PASS |
| sameCurrencyEmployersRemainSeparated | PASS |
| regularPay | PASS |
| kwdPrecision | PASS |
| deductionsAreRecordedOnly | PASS |
| percentageAllowance | PASS |
| sameGrossWithMissingRateIsIncomplete | PASS |
| wrongEmployerBlocked | PASS |
| extremeExponentRejected | PASS |
| currencyCannotBeMixed | PASS |
| hoursMismatchIndependentOfPay | PASS |
| overlappingWorkNeedsReview | PASS |
| netReconciliationFlag | PASS |
| boundaryStartAllocation | PASS |
| fixedAllowance | PASS |
| cancelledDoesNotCount | PASS |
| allowanceWindowAcrossMidnight | PASS |
| boundaryEndAllocation | PASS |
| payPeriodSplitAndFixedAllowanceDoesNotDuplicate | PASS |
| excessiveDecimalPrecisionRejected | PASS |
| missingBreakdownIsNotFullMatch | PASS |
| paidBreakRemainsPaid | PASS |
| componentsNeedReconciliation | PASS |
| comparisonIsDeterministic | PASS |
| netNeverReplacesGross | PASS |
| autumnContractual | PASS |
| negativeHoursRejected | PASS |
| overlappingUnpaidBreaksAreUnioned | PASS |
| overtimeCannotExceedPaidWork | PASS |
| currencyPrecisionValidated | PASS |
| duplicateShiftRejected | PASS |
| overlappingOvertimeRulesChoosePriority | PASS |
| exactMatch | PASS |

## com.shiftrovia.core.PlanningTest

Tests: 7; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| requestedLeaveDoesNotReduceApprovedBalance | PASS |
| ambiguousRotaTimeRequiresCorrection | PASS |
| fourDayRotationProducesFourShiftsInEightDays | PASS |
| regenerationPreservesEditedOccurrences | PASS |
| leapYearBoundary | PASS |
| hourlyLeaveAndEmployerIsolation | PASS |
| datesBeforeAnchorUseCycleCorrectly | PASS |

## com.shiftrovia.app.FormatsTest

Tests: 6; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| yenUsesNoFractionalDigits | PASS |
| preciseRateIsNotRoundedToTwoDecimals | PASS |
| kwdKeepsThreeDecimalsInAnEnglishLocale | PASS |
| grossDifferenceKeepsItsSign | PASS |
| unknownIsNeverRenderedAsZero | PASS |
| germanFormattingUsesCommaForCurrencyFraction | PASS |

## com.shiftrovia.app.SnapshotTest

Tests: 6; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| csvEscapesQuotationMarksAndFormulaStarts | PASS |
| repeatingFractionLedgerAmountsPersistAsStrings | PASS |
| futureRateEditCannotMutateSerializedSnapshot | PASS |
| savedComparisonRetainsAllRowsAndFindings | PASS |
| shiftRateAndRulesRoundTripExactly | PASS |
| optionalPayslipAmountsRetainNullAndScale | PASS |
