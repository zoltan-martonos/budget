package com.example.springjpa.service;

import com.example.springjpa.api.dto.BudgetDashboardResponse;
import com.example.springjpa.api.dto.WeeklySpendResponse;
import com.example.springjpa.domain.BudgetSettings;
import com.example.springjpa.domain.Expense;
import com.example.springjpa.repository.BudgetSettingsRepository;
import com.example.springjpa.repository.BudgetUserRepository;
import com.example.springjpa.repository.ExpenseRepository;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BudgetServiceTest {

    @Test
    void monthlyExpensesAndWeeklySpendingUseTheSameUserDateBoundedSnapshot() {
        long userId = 42L;
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .minusWeeks(1);
        YearMonth selectedMonth = YearMonth.from(weekStart);
        LocalDate budgetStart = selectedMonth.atDay(1).minusDays(1);

        Expense priorMonthExpense = expense(1L, budgetStart, 500L);
        Expense firstSelectedMonthExpense = expense(2L, weekStart, 1_200L);
        Expense secondSelectedMonthExpense = expense(3L, weekStart.plusDays(2), 800L);
        Expense differentSnapshotExpense = expense(4L, weekStart.plusDays(1), 9_999L);

        BudgetSettingsRepository settingsRepository = mock(BudgetSettingsRepository.class);
        BudgetUserRepository userRepository = mock(BudgetUserRepository.class);
        ExpenseRepository expenseRepository = mock(ExpenseRepository.class);
        when(settingsRepository.findById(userId)).thenReturn(Optional.of(
                new BudgetSettings(userId, budgetStart)));
        when(expenseRepository.findByUser_IdAndSpentOnBetweenOrderBySpentOnAscIdAsc(
                userId, budgetStart, today))
                .thenReturn(List.of(priorMonthExpense, firstSelectedMonthExpense, secondSelectedMonthExpense));
        when(expenseRepository.findByUser_IdAndSpentOnBetweenOrderBySpentOnDescIdDesc(
                anyLong(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(differentSnapshotExpense));

        BudgetDashboardResponse dashboard = new BudgetService(
                settingsRepository, userRepository, expenseRepository)
                .getDashboard(userId, selectedMonth.toString());

        assertEquals(List.of(3L, 2L), dashboard.expenses().stream()
                .map(expense -> expense.id())
                .toList());
        WeeklySpendResponse selectedWeek = dashboard.weeklySpending().stream()
                .filter(week -> week.weekStart().equals(weekStart))
                .findFirst()
                .orElseThrow();
        assertEquals(2_000L, selectedWeek.spentCents());

        verify(expenseRepository).findByUser_IdAndSpentOnBetweenOrderBySpentOnAscIdAsc(
                userId, budgetStart, today);
        verify(expenseRepository, never()).findByUser_IdAndSpentOnBetweenOrderBySpentOnDescIdDesc(
                anyLong(), any(LocalDate.class), any(LocalDate.class));
    }

    private Expense expense(Long id, LocalDate spentOn, long amountCents) {
        Expense expense = mock(Expense.class);
        when(expense.getId()).thenReturn(id);
        when(expense.getSpentOn()).thenReturn(spentOn);
        when(expense.getAmountCents()).thenReturn(amountCents);
        return expense;
    }
}
