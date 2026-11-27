package com.shiftrovia.core

import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A period-specific user record, not an inferred contractual or statutory entitlement. */
data class SalaryPayment(val id:String,val employerId:String,val start:LocalDate,val endInclusive:LocalDate,
    val currency:String,val basePay:BigDecimal,val confirmed:Boolean=false,val includeExtras:Boolean=false,
    val annualAmount:BigDecimal?=null,val paymentsPerYear:Int?=null,val notes:String="",val bonus:BigDecimal=ZERO,val adjustment:BigDecimal=ZERO,val requiresNextPeriod:Boolean=true) {
    init {
        MoneyPolicy(currency);validateAmount(basePay);require(basePay>=ZERO)
        require(endInclusive>=start && ChronoUnit.DAYS.between(start,endInclusive)<=366)
        require((annualAmount==null)==(paymentsPerYear==null))
        annualAmount?.let{validateAmount(it);require(it>=ZERO);require(paymentsPerYear!! in 1..366)}
        if(annualAmount!=null && basePay.compareTo(annualPeriodPay(annualAmount,paymentsPerYear!!,currency))!=0)require(notes.isNotBlank()){"Explain the adjusted salary amount"}
        require(notes.length<=4000)
        validateAmount(bonus);validateAmount(adjustment);require(bonus>=ZERO&&basePay+bonus+adjustment>=ZERO)
        if(adjustment.compareTo(ZERO)!=0)require(notes.isNotBlank()){"Explain salary adjustments"}
    }
}
fun annualPeriodPay(annual:BigDecimal,payments:Int,currency:String):BigDecimal {
    validateAmount(annual);require(annual>=ZERO && payments in 1..366)
    return MoneyPolicy(currency).round(annual.divide(BigDecimal(payments),MathContext.DECIMAL128))
}
object PayEngine {
    fun calculate(period:PayPeriod,shifts:List<Shift>,salaries:List<SalaryPayment>,weeklyContextConfirmed:Boolean=false):Estimate {
        val selected=salaries.filter{it.employerId==period.employerId && it.currency==period.currency && it.start<=period.endInclusive && it.endInclusive>=period.start}
        val exact=selected.singleOrNull()?.takeIf{it.start==period.start && it.endInclusive==period.endInclusive}
        val base=EarningsEngine.calculate(period,shifts,weeklyContextConfirmed,exact)
        fun unavailable(issue:Issue)=base.copy(issues=base.issues+issue,lines=base.lines.filter{it.category==Category.REGULAR||it.category==Category.OVERTIME}.map{it.copy(exactAmount=ZERO,rate=null,note="salary scope incomplete; hours only; money unknown",amountKnown=false)})
        return when {
            selected.size>1->unavailable(Issue.SALARY_CONFLICT)
            selected.isNotEmpty()&&exact==null->unavailable(Issue.SALARY_PERIOD_MISMATCH)
            selected.isEmpty()&&salaries.filter{it.employerId==period.employerId&&it.currency==period.currency&&it.endInclusive<period.start}.maxByOrNull{it.endInclusive}?.requiresNextPeriod==true->unavailable(Issue.MISSING_SALARY_PERIOD)
            else->base
        }
    }
}
