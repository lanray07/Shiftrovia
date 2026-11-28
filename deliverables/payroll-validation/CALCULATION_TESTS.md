# Calculation and snapshot test evidence

Only executed JVM JUnit results are listed here. Executed native instrumentation and screenshots are recorded separately under native-validation and the release-readiness report.

## com.shiftrovia.core.AllowanceEditingTest

Tests: 5; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| multipleEntriesUseIndependentFiltersAndDoNotCompound | PASS |
| editedCopiesCannotMutatePreviousRecords | PASS |
| labelIsBounded | PASS |
| duplicateIdentifiersCannotDoubleCount | PASS |
| overtimeEligibilityIsPerEntry | PASS |

## com.shiftrovia.core.AssistantCommandsTest

Tests: 14; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| duplicateOptionsAndUnknownClausesRejected | PASS |
| unspecifiedRateIsNotInvented | PASS |
| richerDraftProducesExactRecordedPayAfterExplicitCompletion | PASS |
| canonicalQueriesAndLocalizedQueriesAreTyped | PASS |
| overtimeCannotExceedPaidDuration | PASS |
| queryWithExtraInstructionsDoesNotExecute | PASS |
| invalidBreaksRejected | PASS |
| invalidMoneyAndMultiplierRejected | PASS |
| paidAndUnpaidBreaksRemainSeparate | PASS |
| ambiguousDstBreakRequiresCorrection | PASS |
| overlappingBreaksRejected | PASS |
| explicitEmployerAndZoneAreReviewable | PASS |
| adjacentBreaksAreValid | PASS |
| nextShiftSummaryRespectsCurrency | PASS |

## com.shiftrovia.core.CalendarExportTest

Tests: 2; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| multibyteLinesStayWithinLimit | PASS |
| utcTimesAndEscapedSummary | PASS |

## com.shiftrovia.core.EncryptedBackupTest

Tests: 6; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| tamperingIsAuthenticated | PASS |
| shortPasswordRejected | PASS |
| repeatedBackupsUseDifferentSaltAndIv | PASS |
| invalidEnvelopeRejected | PASS |
| wrongPasswordDoesNotReturnPlaintext | PASS |
| portableRoundTrip | PASS |

## com.shiftrovia.core.FixedPaymentTest

Tests: 8; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| automaticOvertimeRequiresExplicitSeparateArrangement | PASS |
| unpaidBreakChangesAllocationButNotAgreedPayment | PASS |
| mixedHourlyAndFixedIsRejected | PASS |
| noPaidMinutesIsRejected | PASS |
| fixedPaymentIsBasicPayWithoutInventingOvertime | PASS |
| percentageAllowanceUsesFixedBase | PASS |
| splitPeriodsKeepExactUnroundedShares | PASS |
| explicitCurrencyRoundingIsAppliedOncePerCategory | PASS |

## com.shiftrovia.core.PayCalendarTest

Tests: 4; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| fortnightIncludesDayBeforeAnchor | PASS |
| monthEndAnchorDoesNotDrift | PASS |
| leapMonthBoundary | PASS |
| monthlyMidmonth | PASS |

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

## com.shiftrovia.core.ReminderCadenceTest

Tests: 3; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| todayBeforeNineIsIncludedButDeliveredReminderAdvances | PASS |
| localNineSurvivesDstAndUsesRequestedFrequency | PASS |
| monthEndDoesNotSkipFebruaryOrDrift | PASS |

## com.shiftrovia.core.SalaryAssistantTest

Tests: 24; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| missingHourlyRatesRemainUnknownWhileKnownAllowancesStayVisible | PASS |
| exactDraftAndOvernightAreReviewable | PASS |
| salaryWorksWithoutInventedWorkOrHourlyRate | PASS |
| conflictingDatesRejected | PASS |
| adjustmentsRequireExplanation | PASS |
| recordedBonusAndExplainedAdjustmentHaveSeparateLedgerCategories | PASS |
| explicitExtrasUseRecordedRates | PASS |
| salaryRetainsRecordedWorkValidationGuards | PASS |
| salaryCannotCrossEmployerOrCurrencyScope | PASS |
| dstAmbiguityRequiresClarification | PASS |
| summariesRespectScope | PASS |
| annualCalculatorUsesExplicitPaymentCount | PASS |
| salaryDoesNotDoubleCountHourlyBaseOrExtras | PASS |
| overlappingAndPartialPeriodsBlock | PASS |
| missingSalaryMoneyStaysUnknownInTheComparisonRows | PASS |
| localeCaseFoldingAndArabicDiacriticsAreHandled | PASS |
| ambiguousDateRejected | PASS |
| adjustedSalaryNeedsExplanation | PASS |
| annualSnapshotIsIndependentOfFutureChanges | PASS |
| missingNextSalaryPeriodCannotSilentlyRevertToHourly | PASS |
| missingExtraRateBlocksComparison | PASS |
| unsupportedCompoundsDoNotMatchEmbeddedRelativeWords | PASS |
| localizedRelativeDate | PASS |
| unconfirmedSalaryCannotMatch | PASS |

## com.shiftrovia.core.WorkloadAlertsTest

Tests: 14; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| disabledHasNoAlerts | PASS |
| displayZoneControlsDays | PASS |
| midnightEndDoesNotOccupyNextDay | PASS |
| overlapsAcrossEmployersCountOnce | PASS |
| invalidThresholdsRejected | PASS |
| restUsesPreviousPeriodAndExactThresholdIsAccepted | PASS |
| overnightOccupiesBothDates | PASS |
| futureWorkOutsideRangeCannotAlert | PASS |
| consecutiveDaysCrossViewingBoundaryAndEmployers | PASS |
| adjacentWorkHasZeroRestButNoOverlap | PASS |
| dstRestUsesElapsedTime | PASS |
| cancelledIsExcluded | PASS |
| nestedWorkCannotInventRest | PASS |
| zeroDisablesThresholds | PASS |

## com.shiftrovia.core.WorkloadTest

Tests: 3; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| nestedOverlapDoesNotInventRest | PASS |
| overnightWorkCountsBothDatesAndCancelledWorkIsExcluded | PASS |
| adjacentShiftsAreNotOverlapping | PASS |

## com.shiftrovia.app.AllowanceCodecTest

Tests: 2; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| independentEntriesAndLabelsRoundTripExactly | PASS |
| olderSnapshotsWithoutLabelsRemainReadable | PASS |

## com.shiftrovia.app.DisplayPreferencesTest

Tests: 4; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| regionChangesFormattingWithoutChangingLanguage | PASS |
| deviceClockAndTwelveHourChoices | PASS |
| isoDateAndTwentyFourHourAreExplicit | PASS |
| invalidRegionCurrencyAndClockFail | PASS |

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

## com.shiftrovia.app.PayContextTest

Tests: 2; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| midnightBoundaryUsesConfiguredPayZone | PASS |
| configuredZoneIsEmployerScopedAndFallbackIsExplicit | PASS |

## com.shiftrovia.app.ReceiptTokenTest

Tests: 7; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| wrongUserIsRejected | PASS |
| verifiedActiveReceipt | PASS |
| sandboxIsNotProductionEntitlement | PASS |
| cancellationCannotRemainActive | PASS |
| expiredProofIsNotGranted | PASS |
| wrongSkuIsRejected | PASS |
| alteredPayloadFailsSignature | PASS |

## com.shiftrovia.app.SnapshotTest

Tests: 10; failures: 0; errors: 0; skipped: 0.

| Test | Status |
|---|---|
| csvEscapesQuotationMarksAndFormulaStarts | PASS |
| repeatingFractionLedgerAmountsPersistAsStrings | PASS |
| futureRateEditCannotMutateSerializedSnapshot | PASS |
| fixedPaymentAndSelectedRoundingSurviveSnapshot | PASS |
| unknownLedgerAmountsDoNotBecomeZeroAfterSerialization | PASS |
| salarySnapshotKeepsAnnualInputsAndConfirmedPeriod | PASS |
| savedComparisonRetainsAllRowsAndFindings | PASS |
| shiftRateAndRulesRoundTripExactly | PASS |
| historicalSnapshotsDefaultToOriginalRounding | PASS |
| optionalPayslipAmountsRetainNullAndScale | PASS |
