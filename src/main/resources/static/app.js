const API = '/api/atm';
let st = {
    view: 'loginView',
    loginStep: 0,      // 0=customer ID, 1=PIN
    buf: '',
    customerId: null,
    customerName: null,
    accounts: [],
    currentAccount: null,
    action: '',
    pinStep: 0,        // 0=old, 1=new, 2=confirm
    oldPin: '',
    newPin: ''
};

// ─── UTILITIES ─────────────────────────────────────────────────────────────
const $ = id => document.getElementById(id);
const fmt = n => '₹' + parseFloat(n || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

function go(viewId) {
    document.querySelectorAll('.view').forEach(v => {
        v.classList.remove('active');
        v.classList.add('hidden');
    });
    const el = $(viewId);
    el.classList.remove('hidden');
    el.classList.add('active');
    st.view = viewId;
    st.buf = '';
    syncInputs();
}

function syncInputs() {
    const buf = st.buf;
    if (st.view === 'loginView') {
        if (st.loginStep === 0) {
            $('custDisplay').textContent = buf || '_';
        } else {
            $('pinDisplay').textContent = buf.length ? '•'.repeat(buf.length) : '_';
        }
    } else if (st.view === 'amountView') {
        const val = parseInt(buf || '0');
        $('amountDisplay').textContent = '₹' + val.toLocaleString('en-IN');
    } else if (st.view === 'pinChangeView') {
        $('pinChangeDisplay').textContent = buf.length ? '•'.repeat(buf.length) : '_';
    }
}

function showMsg(icon, title, body, sub, nextView, delay) {
    $('msgIcon').textContent = icon;
    $('msgTitle').textContent = title;
    $('msgBody').textContent = body;
    $('msgSub').textContent = sub || '';
    $('msgActions').innerHTML = '';
    go('messageView');
    if (delay > 0 && nextView) setTimeout(() => go(nextView), delay);
}

// ─── NUMPAD INPUT ───────────────────────────────────────────────────────────
document.querySelectorAll('.nkey[data-v]').forEach(btn => {
    btn.addEventListener('click', () => {
        if (st.buf.length < 12) {
            st.buf += btn.getAttribute('data-v');
            syncInputs();
        }
    });
});

$('keyClear').addEventListener('click', () => {
    st.buf = st.buf.slice(0, -1) || '';
    syncInputs();
});

$('keyCancel').addEventListener('click', () => goBack());

$('keyEnter').addEventListener('click', () => handleEnter());

// ─── GLOBAL BACK/CANCEL ─────────────────────────────────────────────────────
function goBack() {
    const v = st.view;
    if (v === 'amountView' || v === 'balanceView' || v === 'historyView' || v === 'pinChangeView') {
        go('dashboardView');
    } else if (v === 'dashboardView' || v === 'accountSelectView') {
        logout();
    } else if (v === 'loginView') {
        if (st.loginStep > 0) { st.loginStep = 0; st.buf = ''; syncInputs(); resetLoginDisplay(); }
    }
}

function resetLoginDisplay() {
    $('custDisplay').textContent = '_';
    $('pinDisplay').textContent = '_';
    $('loginError').textContent = '';
}

// ─── LOGIN FLOW ─────────────────────────────────────────────────────────────
async function handleEnter() {
    const v = st.view, buf = st.buf;

    if (v === 'loginView') {
        if (st.loginStep === 0) {
            if (!buf) return;
            st.customerId = buf;
            st.buf = '';
            st.loginStep = 1;
            syncInputs();
        } else {
            if (!buf) return;
            const pin = buf;
            showMsg('⏳', 'AUTHORIZING', 'Please wait...', '', '', 0);
            try {
                const res = await fetch(`${API}/login`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ accountNumber: st.customerId, pin }) // st.customerId here actually holds the entered acct #
                });
                const data = await res.json();
                if (data.success) {
                    st.customerId = data.customerId; // Store actual customerId for PIN change
                    st.customerName = data.customerName;
                    st.accounts = data.accounts;
                    renderAccountSelect();
                    go('accountSelectView');
                } else {
                    st.loginStep = 0;
                    st.buf = '';
                    go('loginView');
                    syncInputs();
                    $('loginError').textContent = data.message;
                }
            } catch {
                st.loginStep = 0;
                go('loginView');
                $('loginError').textContent = '⚠ Connection error. Retry.';
            }
        }
        return;
    }

    if (v === 'amountView') { await handleAmountConfirm(); return; }
    if (v === 'pinChangeView') { await handlePinStep(); return; }
}

// ─── ACCOUNT SELECT ─────────────────────────────────────────────────────────
function renderAccountSelect() {
    $('custName').textContent = st.customerName.split(' ')[0];
    const container = $('acctMenuBtns');
    container.innerHTML = '';
    st.accounts.forEach((acc, i) => {
        const btn = document.createElement('button');
        btn.className = 'menu-item';
        btn.innerHTML = `${acc.accountType === 'SAVINGS' ? '🏦' : '🏢'} ${acc.accountType} A/C &nbsp;&nbsp; <b>${acc.accountNumber}</b> &nbsp;&nbsp; <span style="color:#4ade80">${fmt(acc.balance)}</span>`;
        btn.onclick = () => selectAccount(i);
        container.appendChild(btn);
    });
}

function selectAccount(idx) {
    st.currentAccount = { ...st.accounts[idx] };
    $('displayAct').textContent = `${st.currentAccount.accountType} | ${st.currentAccount.accountNumber}`;
    $('displayBal').textContent = fmt(st.currentAccount.balance);
    go('dashboardView');
}

// ─── DASHBOARD ACTIONS ──────────────────────────────────────────────────────
function startAction(action) {
    st.action = action;
    $('amountTitle').textContent = action === 'withdraw' ? '💵 WITHDRAW CASH' : '📥 DEPOSIT CASH';
    $('amountError').textContent = '';
    go('amountView');
}

$('confirmAmountBtn').addEventListener('click', handleAmountConfirm);

async function handleAmountConfirm() {
    const amount = parseInt(st.buf || '0').toFixed(0);
    if (parseFloat(amount) <= 0) {
        $('amountError').textContent = 'Please enter a valid amount.';
        return;
    }
    showMsg('⏳', 'PROCESSING', 'Please wait...', '', '', 0);
    try {
        const res = await fetch(`${API}/${st.action}`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ accountNumber: st.currentAccount.accountNumber, amount })
        });
        const data = await res.json();
        if (data.success) {
            st.currentAccount.balance = data.balance;
            st.accounts = st.accounts.map(a => a.accountNumber === st.currentAccount.accountNumber ? { ...a, balance: data.balance } : a);
            $('displayBal').textContent = fmt(data.balance);

            $('msgIcon').textContent = '✅';
            $('msgTitle').textContent = 'SUCCESS';
            $('msgBody').textContent = data.message;
            $('msgSub').textContent = `TX#${data.txId} | ${data.timestamp}`;
            $('msgActions').innerHTML = `
                <button class="menu-item" style="margin-bottom:6px;" onclick="downloadReceipt(${data.txId})">🧾 PRINT RECEIPT</button>
                <button class="menu-item" onclick="go('dashboardView')">⬅ BACK TO MENU</button>`;
        } else {
            $('msgIcon').textContent = '🚫';
            $('msgTitle').textContent = 'DECLINED';
            $('msgBody').textContent = data.message;
            $('msgSub').textContent = '';
            $('msgActions').innerHTML = `<button class="menu-item" onclick="go('dashboardView')">⬅ BACK TO MENU</button>`;
        }
    } catch {
        $('msgIcon').textContent = '⚠️';
        $('msgTitle').textContent = 'ERROR';
        $('msgBody').textContent = 'Connection error. Please try again.';
        $('msgActions').innerHTML = `<button class="menu-item" onclick="go('dashboardView')">⬅ BACK</button>`;
    }
}

// ─── BALANCE ────────────────────────────────────────────────────────────────
async function showBalance() {
    try {
        const res = await fetch(`${API}/balance?accountNumber=${st.currentAccount.accountNumber}`);
        const data = await res.json();
        $('balanceAmt').textContent = fmt(data.balance);
        $('dailyUsed').textContent = fmt(data.dailyWithdrawalTotal);
        $('dailyLimit').textContent = fmt(data.dailyWithdrawalLimit);
        go('balanceView');
    } catch { alert('Could not fetch balance.'); }
}

// ─── HISTORY ────────────────────────────────────────────────────────────────
async function showHistory() {
    try {
        const res = await fetch(`${API}/transactions?accountNumber=${st.currentAccount.accountNumber}`);
        const data = await res.json();
        const txs = data.transactions.slice(0, 5);
        const list = $('historyList');
        if (txs.length === 0) {
            list.innerHTML = '<p style="color:#64748b; font-size:11px;">No transactions yet.</p>';
        } else {
            list.innerHTML = txs.map(tx => {
                const isCredit = tx.type === 'DEPOSIT';
                return `<div class="tx-item">
                    <span class="${isCredit ? 'tx-credit' : 'tx-debit'}">${isCredit ? '+' : '-'}${fmt(tx.amount)} ${tx.type}</span>
                    &nbsp; <span style="color:#4ade80; font-size:9.5px;">Bal: ${fmt(tx.balanceAfter)}</span>
                    <br><span class="tx-ts">${tx.timestamp}</span>
                </div>`;
            }).join('');
        }
        go('historyView');
    } catch { alert('Could not fetch history.'); }
}

// ─── CHANGE PIN ─────────────────────────────────────────────────────────────
function openPinChange() {
    st.pinStep = 0;
    st.oldPin = '';
    st.newPin = '';
    st.buf = '';
    $('pinChangeLabel').textContent = 'ENTER CURRENT PIN';
    $('pinChangeError').textContent = '';
    go('pinChangeView');
}

$('confirmPinBtn').addEventListener('click', handlePinStep);

async function handlePinStep() {
    const entered = st.buf;
    if (!entered || entered.length < 4) {
        $('pinChangeError').textContent = 'PIN must be at least 4 digits.';
        return;
    }
    $('pinChangeError').textContent = '';
    if (st.pinStep === 0) {
        st.oldPin = entered;
        st.buf = '';
        st.pinStep = 1;
        $('pinChangeLabel').textContent = 'ENTER NEW PIN (min 4 digits)';
        $('confirmPinBtn').textContent = '✓ NEXT';
        syncInputs();
    } else if (st.pinStep === 1) {
        st.newPin = entered;
        st.buf = '';
        st.pinStep = 2;
        $('pinChangeLabel').textContent = 'CONFIRM NEW PIN';
        $('confirmPinBtn').textContent = '✓ CONFIRM';
        syncInputs();
    } else {
        if (entered !== st.newPin) {
            $('pinChangeError').textContent = 'PINs do not match. Try again.';
            st.pinStep = 1;
            st.buf = '';
            $('pinChangeLabel').textContent = 'ENTER NEW PIN AGAIN';
            syncInputs();
            return;
        }
        showMsg('⏳', 'PROCESSING', 'Changing PIN...', '', '', 0);
        try {
            const res = await fetch(`${API}/change-pin`, {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ customerId: st.customerId, oldPin: st.oldPin, newPin: entered })
            });
            const data = await res.json();
            if (data.success) {
                $('msgIcon').textContent = '🔐';
                $('msgTitle').textContent = 'PIN CHANGED';
                $('msgBody').textContent = 'Your PIN has been updated successfully.';
                $('msgSub').textContent = 'Please remember your new PIN.';
                $('msgActions').innerHTML = `<button class="menu-item" onclick="go('dashboardView')">⬅ BACK TO MENU</button>`;
            } else {
                $('msgIcon').textContent = '❌';
                $('msgTitle').textContent = 'FAILED';
                $('msgBody').textContent = data.message;
                $('msgActions').innerHTML = `<button class="menu-item" onclick="openPinChange()">🔄 TRY AGAIN</button>`;
            }
        } catch {
            $('msgIcon').textContent = '⚠️';
            $('msgTitle').textContent = 'ERROR';
            $('msgBody').textContent = 'Connection error.';
            $('msgActions').innerHTML = `<button class="menu-item" onclick="go('dashboardView')">⬅ BACK</button>`;
        }
    }
}

// ─── RECEIPT ────────────────────────────────────────────────────────────────
function downloadReceipt(txId) {
    const link = document.createElement('a');
    link.href = `${API}/receipt?txId=${txId}`;
    link.download = `receipt_${txId}.txt`;
    link.style.display = 'none';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    
    // Add visual feedback (optional but nice)
    const slot = document.querySelector('.wide-slot');
    if (slot) {
        slot.style.boxShadow = '0 0 15px #4ade80, inset 0 2px 6px rgba(0,0,0,0.9)';
        setTimeout(() => slot.style.boxShadow = 'inset 0 2px 6px rgba(0,0,0,0.9)', 1500);
    }
}

// ─── LOGOUT ─────────────────────────────────────────────────────────────────
function logout() {
    showMsg('👋', 'THANK YOU', `Goodbye, ${st.customerName || 'Customer'}!`, 'Please take your card.', '', 0);
    setTimeout(() => {
        st = { view: 'loginView', loginStep: 0, buf: '', customerId: null, customerName: null, accounts: [], currentAccount: null, action: '', pinStep: 0, oldPin: '', newPin: '' };
        go('loginView');
        resetLoginDisplay();
    }, 2200);
}

// Init
go('loginView');
