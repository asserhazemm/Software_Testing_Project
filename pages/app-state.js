/**
 * Shared client-side store & business-rule engine for the Banking System GUI pages.
 * Uses localStorage so changes made on admin.html (e.g., Suspend) immediately
 * propagate to dashboard.html (including across open tabs via the storage event).
 */
(function (global) {
  "use strict";

  const STORAGE_KEY = "banking_system_state_v1";
  const SESSION_KEY = "banking_system_session_v1";
  const DAILY_TRANSFER_LIMIT = 1000.0;

  // Authoritative 20-cell transition matrix (Section 4b of Guidelines)
  const STATE_TRANSITIONS = {
    Unverified: {
      AdminVerify: "Verified",
      AdminReject: "Closed"
    },
    Verified: {
      Violation: "Suspended",
      AdminClose: "Closed"
    },
    Suspended: {
      AdminClose: "Closed",
      Appeal: "Verified"
    },
    Closed: {}
  };

  // Feature access rules per state (dashboard GUI spec + authoritative state spec)
  const FEATURE_MATRIX = {
    Unverified: { deposit: false, withdraw: false, transfer: false },
    Verified:   { deposit: true,  withdraw: true,  transfer: true  },
    Suspended:  { deposit: true,  withdraw: false, transfer: false },
    Closed:     { deposit: false, withdraw: false, transfer: false }
  };

  function getDefaultState() {
    const today = getTodayKey();
    return {
      accounts: [
        {
          accountNumber: "ACC-1001",
          owner: "Hamzah Elleithy",
          balance: 2500.0,
          status: "Verified",
          dailyTransferred: 0.0,
          lastTransferDate: today
        },
        {
          accountNumber: "ACC-1002",
          owner: "Sara Mansour",
          balance: 850.0,
          status: "Suspended",
          dailyTransferred: 0.0,
          lastTransferDate: today
        },
        {
          accountNumber: "ACC-1003",
          owner: "Omar Hassan",
          balance: 0.0,
          status: "Closed",
          dailyTransferred: 0.0,
          lastTransferDate: today
        },
        {
          accountNumber: "ACC-1004",
          owner: "Lina Farouk",
          balance: 0.0,
          status: "Unverified",
          dailyTransferred: 0.0,
          lastTransferDate: today
        }
      ],
      transactions: [
        {
          timestamp: new Date().toLocaleString(),
          accountNumber: "ACC-1001",
          type: "Deposit",
          amount: 2500.0,
          detail: "Opening verified balance"
        }
      ],
      auditLog: [
        {
          timestamp: new Date().toLocaleString(),
          accountNumber: "SYSTEM",
          event: "Initialize",
          transition: "Seeded demo accounts (ACC-1001..ACC-1004)",
          actor: "System",
          outcome: "OK"
        }
      ]
    };
  }

  function getTodayKey() {
    return new Date().toISOString().slice(0, 10);
  }

  function formatCurrency(amount) {
    return "$" + Number(amount).toLocaleString("en-US", {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    });
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        const initial = getDefaultState();
        saveState(initial);
        return initial;
      }
      const parsed = JSON.parse(raw);
      if (!parsed || !Array.isArray(parsed.accounts)) {
        const fallback = getDefaultState();
        saveState(fallback);
        return fallback;
      }
      return parsed;
    } catch (e) {
      return getDefaultState();
    }
  }

  function saveState(state) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  function resetDemoState() {
    const initial = getDefaultState();
    saveState(initial);
    return initial;
  }

  function getSession() {
    try {
      const raw = localStorage.getItem(SESSION_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch (e) {
      return null;
    }
  }

  function setSession(clientId, role) {
    localStorage.setItem(SESSION_KEY, JSON.stringify({ clientId, role }));
  }

  function clearSession() {
    localStorage.removeItem(SESSION_KEY);
  }

  function findAccount(state, accountNumber) {
    return state.accounts.find((a) => a.accountNumber === accountNumber) || null;
  }

  function refreshDailyTransferCounter(account) {
    const today = getTodayKey();
    if (account.lastTransferDate !== today) {
      account.dailyTransferred = 0.0;
      account.lastTransferDate = today;
    }
  }

  function getFeaturePermissions(status) {
    return FEATURE_MATRIX[status] || { deposit: false, withdraw: false, transfer: false };
  }

  function getAllowedNextState(currentStatus, eventName) {
    const transitions = STATE_TRANSITIONS[currentStatus];
    if (!transitions) return null;
    return Object.prototype.hasOwnProperty.call(transitions, eventName)
      ? transitions[eventName]
      : null;
  }

  function addAuditEntry(state, accountNumber, event, transition, actor, outcome) {
    state.auditLog.unshift({
      timestamp: new Date().toLocaleString(),
      accountNumber,
      event,
      transition,
      actor,
      outcome
    });
  }

  function addTransaction(state, accountNumber, type, amount, detail) {
    state.transactions.unshift({
      timestamp: new Date().toLocaleString(),
      accountNumber,
      type,
      amount,
      detail
    });
  }

  function validateAmountInput(rawValue) {
    const trimmed = String(rawValue ?? "").trim();
    if (trimmed === "") {
      return { valid: false, message: "Please enter an amount." };
    }
    const numeric = Number(trimmed);
    if (!Number.isFinite(numeric)) {
      return { valid: false, message: "Amount must be a valid number." };
    }
    if (numeric <= 0) {
      return { valid: false, message: "Amount must be greater than $0.00." };
    }
    return { valid: true, value: Math.round(numeric * 100) / 100 };
  }

  function processDeposit(accountNumber, rawAmount) {
    const state = loadState();
    const account = findAccount(state, accountNumber);
    if (!account) {
      return { ok: false, message: "Deposit failed: Account not found." };
    }
    const check = validateAmountInput(rawAmount);
    if (!check.valid) {
      return { ok: false, message: check.message };
    }
    // Backend-style enforcement even if UI disabled attribute is bypassed
    if (!getFeaturePermissions(account.status).deposit) {
      return {
        ok: false,
        message: "Deposit failed: Invalid amount or account closed."
      };
    }

    account.balance = Math.round((account.balance + check.value) * 100) / 100;
    addTransaction(state, accountNumber, "Deposit", check.value, "Client deposit");
    saveState(state);
    return {
      ok: true,
      message: `Deposit successful: ${formatCurrency(check.value)} added to ${accountNumber}.`,
      account
    };
  }

  function processWithdrawal(accountNumber, rawAmount) {
    const state = loadState();
    const account = findAccount(state, accountNumber);
    if (!account) {
      return { ok: false, message: "Withdrawal failed: Account not found." };
    }
    const check = validateAmountInput(rawAmount);
    if (!check.valid) {
      return { ok: false, message: check.message };
    }
    // Backend-style enforcement even if UI disabled attribute is bypassed
    if (!getFeaturePermissions(account.status).withdraw) {
      return {
        ok: false,
        message: "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount."
      };
    }
    if (check.value > account.balance) {
      return {
        ok: false,
        message: "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount."
      };
    }

    account.balance = Math.round((account.balance - check.value) * 100) / 100;
    addTransaction(state, accountNumber, "Withdrawal", check.value, "Client withdrawal");
    saveState(state);
    return {
      ok: true,
      message: `Withdrawal successful: ${formatCurrency(check.value)} withdrawn from ${accountNumber}.`,
      account
    };
  }

  function processTransfer(sourceAccNo, targetAccNo, rawAmount) {
    const state = loadState();
    const source = findAccount(state, sourceAccNo);
    const cleanTarget = String(targetAccNo ?? "").trim();
    const target = findAccount(state, cleanTarget);

    const check = validateAmountInput(rawAmount);
    if (!check.valid) {
      return { ok: false, message: check.message };
    }
    if (!source || !target) {
      return { ok: false, message: "Transfer failed: Account not found." };
    }
    if (source.accountNumber === target.accountNumber) {
      return { ok: false, message: "Transfer failed: Cannot transfer to the same account." };
    }

    refreshDailyTransferCounter(source);

    const allowed = getFeaturePermissions(source.status).transfer;
    const withinLimit =
      check.value <= DAILY_TRANSFER_LIMIT &&
      source.dailyTransferred + check.value <= DAILY_TRANSFER_LIMIT;
    const targetAllowsDeposit = target.status !== "Closed" && target.status !== "Unverified";

    if (!allowed || !targetAllowsDeposit || check.value > source.balance || !withinLimit) {
      return {
        ok: false,
        message: "Transfer failed: Check status, balance, or transfer limit ($1,000.00)."
      };
    }

    source.balance = Math.round((source.balance - check.value) * 100) / 100;
    source.dailyTransferred = Math.round((source.dailyTransferred + check.value) * 100) / 100;
    target.balance = Math.round((target.balance + check.value) * 100) / 100;

    addTransaction(
      state,
      source.accountNumber,
      "Transfer Out",
      check.value,
      `To ${target.accountNumber}`
    );
    addTransaction(
      state,
      target.accountNumber,
      "Transfer In",
      check.value,
      `From ${source.accountNumber}`
    );
    saveState(state);

    return {
      ok: true,
      message: `Transfer successful: ${formatCurrency(check.value)} sent to ${target.accountNumber}.`,
      account: source
    };
  }

  function transitionAccountStatus(accountNumber, eventName, actor) {
    const state = loadState();
    const account = findAccount(state, accountNumber);
    if (!account) {
      return { ok: false, message: `Account ${accountNumber} not found.` };
    }

    const previousStatus = account.status;
    const nextStatus = getAllowedNextState(previousStatus, eventName);

    if (!nextStatus) {
      addAuditEntry(
        state,
        accountNumber,
        eventName,
        `${previousStatus} -> BLOCKED (illegal transition)`,
        actor || "Administrator",
        "BLOCKED"
      );
      saveState(state);
      return {
        ok: false,
        message: `Illegal transition: Cannot perform "${eventName}" when account is ${previousStatus}.`
      };
    }

    account.status = nextStatus;
    addAuditEntry(
      state,
      accountNumber,
      eventName,
      `${previousStatus} -> ${nextStatus}`,
      actor || "Administrator",
      "OK"
    );
    saveState(state);

    return {
      ok: true,
      message: `${accountNumber} updated: ${previousStatus} → ${nextStatus} (${eventName}).`,
      account
    };
  }

  function getStatusBadgeClass(status) {
    switch (status) {
      case "Verified":   return "status-verified";
      case "Suspended":  return "status-suspended";
      case "Closed":     return "status-closed";
      default:           return "status-unverified";
    }
  }

  global.BankApp = {
    STORAGE_KEY,
    SESSION_KEY,
    DAILY_TRANSFER_LIMIT,
    STATE_TRANSITIONS,
    FEATURE_MATRIX,
    loadState,
    saveState,
    resetDemoState,
    getSession,
    setSession,
    clearSession,
    findAccount,
    refreshDailyTransferCounter,
    getFeaturePermissions,
    getAllowedNextState,
    getStatusBadgeClass,
    formatCurrency,
    validateAmountInput,
    processDeposit,
    processWithdrawal,
    processTransfer,
    transitionAccountStatus
  };
})(window);
