import React from 'react';
import { createRoot } from 'react-dom/client';
import {
  AlertTriangle,
  Bell,
  CalendarCheck,
  Check,
  Download,
  Eye,
  FileSpreadsheet,
  Home,
  LogOut,
  RefreshCw,
  Send,
  ShieldCheck,
  Upload,
  UserRound,
  X
} from 'lucide-react';
import './styles.css';

type Role = 'EMPLOYEE' | 'MANAGER';
type WorkType = 'WORK' | 'LEAVE';
type WorkLocation = 'OFFICE' | 'WFH';
type RequestStatus = 'PENDING' | 'APPROVED' | 'REJECTED';
type ValidationStatus = 'NEEDS_HOLIDAY_CONFIRMATION' | 'COMPLETED';

type User = { id: number; name: string; email: string; role: Role; managerId: number | null; employeeCode?: string | null };
type TeamMember = { user: User; activeMismatchCount: number };
type AuthResponse = { token: string; user: User };
type AuthSetup = { hasManagers: boolean; managerSignupRequired: boolean };
type WorkEntry = {
  id: number;
  employeeId: number;
  employeeName: string;
  date: string;
  hoursWorked: number;
  type: WorkType;
  location: WorkLocation;
  status: string;
  source: string;
  reasonCode?: string | null;
  lockedAt?: string | null;
};
type LeaveRequest = {
  id: number;
  employeeName: string;
  date: string;
  leaveType: string;
  comment?: string | null;
  status: RequestStatus;
};
type WfhRequest = {
  id: number;
  employeeName: string;
  date: string;
  reason?: string | null;
  status: RequestStatus;
};
type Mismatch = {
  id: number;
  employeeId: number;
  employeeName: string;
  date: string;
  field: 'TYPE' | 'HOURS';
  excelValue: string;
  systemValue: string;
};
type Holiday = { id: number; date: string; confirmed: boolean };
type ValidationRun = {
  id: number;
  periodLabel: string;
  status: ValidationStatus;
  warnings?: string | null;
  holidays: Holiday[];
  mismatches: Mismatch[];
};
type NotificationItem = { id: number; type: string; message: string; createdAt: string; readAt?: string | null };
type Period = { id: number; label: string; startDate: string; endDate: string; status: string; finalizedAt?: string | null };

const tokenKey = 'validesk_token';
const userKey = 'validesk_user';
const apiBase = import.meta.env.VITE_API_BASE ?? '';

function cycleFor(date = new Date()) {
  const year = date.getFullYear();
  const month = date.getMonth();
  const start = date.getDate() >= 26 ? new Date(year, month, 26) : new Date(year, month - 1, 26);
  const end = new Date(start.getFullYear(), start.getMonth() + 1, 25);
  const label = end.toLocaleString('en-US', { month: 'long' }).toUpperCase() + end.getFullYear();
  return { start: iso(start), end: iso(end), label };
}

function iso(date: Date) {
  const tz = date.getTimezoneOffset() * 60000;
  return new Date(date.getTime() - tz).toISOString().slice(0, 10);
}

function dayLabel(value: string) {
  return new Date(value + 'T00:00:00').toLocaleDateString('en-IN', { day: '2-digit', month: 'short' });
}

function cls(...parts: Array<string | false | null | undefined>) {
  return parts.filter(Boolean).join(' ');
}

function App() {
  const [token, setToken] = React.useState(() => localStorage.getItem(tokenKey) ?? '');
  const [user, setUser] = React.useState<User | null>(() => {
    const saved = localStorage.getItem(userKey);
    return saved ? JSON.parse(saved) : null;
  });

  function acceptAuth(response: AuthResponse) {
    localStorage.setItem(tokenKey, response.token);
    localStorage.setItem(userKey, JSON.stringify(response.user));
    setToken(response.token);
    setUser(response.user);
  }

  function logout() {
    localStorage.removeItem(tokenKey);
    localStorage.removeItem(userKey);
    setToken('');
    setUser(null);
  }

  if (!token || !user) {
    return <AuthScreen onAuth={acceptAuth} />;
  }

  return (
    <Shell user={user} onLogout={logout}>
      {user.role === 'MANAGER' ? <ManagerDashboard token={token} user={user} /> : <EmployeeDashboard token={token} user={user} />}
    </Shell>
  );
}

function Shell({ user, onLogout, children }: { user: User; onLogout: () => void; children: React.ReactNode }) {
  return (
    <div className="app">
      <aside className="rail">
        <div className="brand">
          <ShieldCheck size={25} />
          <span>Validesk</span>
        </div>
        <div className="identity">
          <div className="avatar">{user.name.slice(0, 1).toUpperCase()}</div>
          <div>
            <strong>{user.name}</strong>
            <small>{user.role}</small>
          </div>
        </div>
        <button className="iconText ghost" onClick={onLogout} title="Logout">
          <LogOut size={17} /> Logout
        </button>
      </aside>
      <main className="workspace">{children}</main>
    </div>
  );
}

function AuthScreen({ onAuth }: { onAuth: (response: AuthResponse) => void }) {
  const [mode, setMode] = React.useState<'login' | 'register'>('login');
  const [managers, setManagers] = React.useState<User[]>([]);
  const [setup, setSetup] = React.useState<AuthSetup | null>(null);
  const [error, setError] = React.useState('');
  const [form, setForm] = React.useState({
    name: '',
    email: '',
    password: '',
    role: 'EMPLOYEE' as Role,
    managerId: '',
    employeeCode: '',
    managerSignupCode: ''
  });

  React.useEffect(() => {
    Promise.all([api<User[]>('/users/managers'), api<AuthSetup>('/auth/setup')])
      .then(([managerList, setupInfo]) => {
        setManagers(managerList);
        setSetup(setupInfo);
      })
      .catch(() => {
        setManagers([]);
        setSetup(null);
      });
  }, []);

  React.useEffect(() => {
    if (setup && !setup.hasManagers) {
      setForm((current) => (current.role === 'MANAGER' ? current : { ...current, role: 'MANAGER' }));
    }
  }, [setup]);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setError('');
    try {
      const payload =
        mode === 'login'
          ? { email: form.email, password: form.password }
          : {
              name: form.name,
              email: form.email,
              password: form.password,
              role: form.role,
              managerId: form.role === 'EMPLOYEE' && form.managerId ? Number(form.managerId) : null,
              employeeCode: form.employeeCode || null,
              managerSignupCode: form.role === 'MANAGER' && setup?.managerSignupRequired ? form.managerSignupCode : null
            };
      onAuth(await api<AuthResponse>(mode === 'login' ? '/auth/login' : '/auth/register', { method: 'POST', body: JSON.stringify(payload) }));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Request failed');
    }
  }

  return (
    <div className="authPage">
      <form className="authPanel" onSubmit={submit}>
        <div className="brand big">
          <ShieldCheck size={28} />
          <span>Validesk</span>
        </div>
        <div className="segmented">
          <button type="button" className={mode === 'login' ? 'active' : ''} onClick={() => setMode('login')}>
            Login
          </button>
          <button type="button" className={mode === 'register' ? 'active' : ''} onClick={() => setMode('register')}>
            Register
          </button>
        </div>
        {mode === 'register' && (
          <>
            {setup && !setup.hasManagers && <div className="hint">No manager exists yet. Register the first manager now. No signup code is required for that first account.</div>}
            <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
            <label>
              Role
              <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value as Role })}>
                <option value="EMPLOYEE">Employee</option>
                <option value="MANAGER">Manager</option>
              </select>
            </label>
            {form.role === 'EMPLOYEE' && (
              <>
                <label>
                  Manager
                  <select value={form.managerId} onChange={(e) => setForm({ ...form, managerId: e.target.value })} disabled={!setup?.hasManagers}>
                    <option value="">Select manager</option>
                    {managers.map((manager) => (
                      <option key={manager.id} value={manager.id}>
                        {manager.name}
                      </option>
                    ))}
                  </select>
                </label>
                {!setup?.hasManagers && <div className="hint">Employee accounts can be created after the first manager is registered.</div>}
                <label>Employee ID<input value={form.employeeCode} onChange={(e) => setForm({ ...form, employeeCode: e.target.value })} /></label>
              </>
            )}
            {form.role === 'MANAGER' && setup?.managerSignupRequired && (
              <label>Signup code<input value={form.managerSignupCode} onChange={(e) => setForm({ ...form, managerSignupCode: e.target.value })} required /></label>
            )}
            {form.role === 'MANAGER' && setup && !setup.managerSignupRequired && (
              <div className="hint">Bootstrap mode is active, so the first manager can register without a code.</div>
            )}
          </>
        )}
        <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></label>
        <label>Password<input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></label>
        {error && <div className="error">{error}</div>}
        <button className="primary" type="submit">
          <Send size={17} /> {mode === 'login' ? 'Login' : 'Create account'}
        </button>
      </form>
    </div>
  );
}

function EmployeeDashboard({ token, user }: { token: string; user: User }) {
  const [cycle, setCycle] = React.useState(cycleFor());
  const [entries, setEntries] = React.useState<WorkEntry[]>([]);
  const [leaveRequests, setLeaveRequests] = React.useState<LeaveRequest[]>([]);
  const [wfhRequests, setWfhRequests] = React.useState<WfhRequest[]>([]);
  const [notifications, setNotifications] = React.useState<NotificationItem[]>([]);
  const [leaveForm, setLeaveForm] = React.useState({ startDate: cycle.start, endDate: cycle.start, leaveType: 'CASUAL', comment: '' });
  const [wfhForm, setWfhForm] = React.useState({ startDate: cycle.start, endDate: cycle.start, reason: '' });
  const [message, setMessage] = React.useState('');

  const load = React.useCallback(async () => {
    const qs = `start=${cycle.start}&end=${cycle.end}`;
    const [entryData, leaveData, wfhData, noteData] = await Promise.all([
      api<WorkEntry[]>(`/work-entries?${qs}`, { token }),
      api<LeaveRequest[]>('/leave-requests', { token }),
      api<WfhRequest[]>('/wfh-requests', { token }),
      api<NotificationItem[]>('/notifications', { token })
    ]);
    setEntries(entryData);
    setLeaveRequests(leaveData);
    setWfhRequests(wfhData);
    setNotifications(noteData);
  }, [cycle, token]);

  React.useEffect(() => {
    load().catch((err) => setMessage(err.message));
  }, [load]);

  async function submitLeave(event: React.FormEvent) {
    event.preventDefault();
    await api('/leave-requests', { method: 'POST', token, body: JSON.stringify(leaveForm) });
    setLeaveForm({ ...leaveForm, comment: '' });
    await load();
  }

  async function submitWfh(event: React.FormEvent) {
    event.preventDefault();
    await api('/wfh-requests', { method: 'POST', token, body: JSON.stringify(wfhForm) });
    setWfhForm({ ...wfhForm, reason: '' });
    await load();
  }

  const workDays = entries.filter((entry) => entry.type === 'WORK').length;
  const officeDays = entries.filter((entry) => entry.type === 'WORK' && entry.location === 'OFFICE').length;
  const leaveDays = entries.filter((entry) => entry.type === 'LEAVE').length;

  return (
    <>
      <Topbar title={`Attendance · ${cycle.label}`} onRefresh={load} />
      <section className="metrics">
        <Metric icon={<CalendarCheck />} label="Work" value={workDays} />
        <Metric icon={<Home />} label="Office" value={officeDays} />
        <Metric icon={<UserRound />} label="Leave/Off" value={leaveDays} />
        <Metric icon={<Bell />} label="Unread" value={notifications.filter((n) => !n.readAt).length} />
      </section>

      <section className="toolbar">
        <label>Start<input type="date" value={cycle.start} onChange={(e) => setCycle({ ...cycle, start: e.target.value })} /></label>
        <label>End<input type="date" value={cycle.end} onChange={(e) => setCycle({ ...cycle, end: e.target.value })} /></label>
        <label>Label<input value={cycle.label} onChange={(e) => setCycle({ ...cycle, label: e.target.value })} /></label>
      </section>

      {message && <div className="error">{message}</div>}

      <section className="grid two">
        <div className="panel wide">
          <PanelTitle icon={<CalendarCheck />} title={`${user.name} calendar`} />
          <div className="calendarGrid">
            {entries.map((entry) => (
              <div key={entry.id} className={cls('dayTile', entry.type === 'LEAVE' && 'off', entry.location === 'WFH' && entry.type === 'WORK' && 'remote')}>
                <strong>{dayLabel(entry.date)}</strong>
                <span>{entry.type === 'WORK' ? `${entry.hoursWorked}h` : entry.reasonCode ?? 'OFF'}</span>
                <small>{entry.type === 'WORK' ? entry.location : entry.source}</small>
              </div>
            ))}
          </div>
        </div>

        <div className="stack">
          <form className="panel formPanel" onSubmit={submitLeave}>
            <PanelTitle icon={<CalendarCheck />} title="Leave request" />
            <DateRange form={leaveForm} setForm={setLeaveForm} />
            <label>
              Type
              <select value={leaveForm.leaveType} onChange={(e) => setLeaveForm({ ...leaveForm, leaveType: e.target.value })}>
                {['CASUAL', 'SICK', 'EMERGENCY', 'LT', 'CO', 'CH', 'OTHER'].map((type) => (
                  <option key={type}>{type}</option>
                ))}
              </select>
            </label>
            <label>Comment<textarea value={leaveForm.comment} onChange={(e) => setLeaveForm({ ...leaveForm, comment: e.target.value })} /></label>
            <button className="primary"><Send size={16} /> Submit</button>
          </form>

          <form className="panel formPanel" onSubmit={submitWfh}>
            <PanelTitle icon={<Home />} title="WFH request" />
            <DateRange form={wfhForm} setForm={setWfhForm} />
            <label>Reason<textarea value={wfhForm.reason} onChange={(e) => setWfhForm({ ...wfhForm, reason: e.target.value })} /></label>
            <button className="primary"><Send size={16} /> Submit</button>
          </form>
        </div>
      </section>

      <section className="grid two">
        <RequestTable title="Leave history" rows={leaveRequests} type="leave" />
        <RequestTable title="WFH history" rows={wfhRequests} type="wfh" />
      </section>
    </>
  );
}

function ManagerDashboard({ token }: { token: string; user: User }) {
  const [cycle, setCycle] = React.useState(cycleFor());
  const [team, setTeam] = React.useState<TeamMember[]>([]);
  const [selectedEmployee, setSelectedEmployee] = React.useState<number | null>(null);
  const [entries, setEntries] = React.useState<WorkEntry[]>([]);
  const [leaveRequests, setLeaveRequests] = React.useState<LeaveRequest[]>([]);
  const [wfhRequests, setWfhRequests] = React.useState<WfhRequest[]>([]);
  const [mismatches, setMismatches] = React.useState<Mismatch[]>([]);
  const [runs, setRuns] = React.useState<ValidationRun[]>([]);
  const [periods, setPeriods] = React.useState<Period[]>([]);
  const [files, setFiles] = React.useState<File[]>([]);
  const [fileEmployeeIds, setFileEmployeeIds] = React.useState<Record<string, string>>({});
  const [activeRun, setActiveRun] = React.useState<ValidationRun | null>(null);
  const [message, setMessage] = React.useState('');

  const load = React.useCallback(async () => {
    const [teamData, leaveData, wfhData, mismatchData, runData, periodData] = await Promise.all([
      api<TeamMember[]>('/users/team', { token }),
      api<LeaveRequest[]>('/leave-requests', { token }),
      api<WfhRequest[]>('/wfh-requests', { token }),
      api<Mismatch[]>('/mismatches', { token }),
      api<ValidationRun[]>('/validation-runs', { token }),
      api<Period[]>('/periods', { token })
    ]);
    setTeam(teamData);
    setLeaveRequests(leaveData);
    setWfhRequests(wfhData);
    setMismatches(mismatchData);
    setRuns(runData);
    setPeriods(periodData);
    setSelectedEmployee((current) => current ?? teamData[0]?.user.id ?? null);
  }, [token]);

  React.useEffect(() => {
    load().catch((err) => setMessage(err.message));
  }, [load]);

  React.useEffect(() => {
    if (!selectedEmployee) {
      setEntries([]);
      return;
    }
    api<WorkEntry[]>(`/work-entries?employeeId=${selectedEmployee}&start=${cycle.start}&end=${cycle.end}`, { token })
      .then(setEntries)
      .catch((err) => setMessage(err.message));
  }, [selectedEmployee, cycle, token]);

  async function decide(kind: 'leave' | 'wfh', id: number, action: 'approve' | 'reject') {
    await api(`/${kind === 'leave' ? 'leave-requests' : 'wfh-requests'}/${id}/${action}`, { method: 'POST', token, body: '{}' });
    await load();
  }

  async function upload(event: React.FormEvent) {
    event.preventDefault();
    const form = new FormData();
    files.forEach((file) => {
      form.append('files', file);
      const mapped = fileEmployeeIds[file.name];
      form.append('employeeIds', mapped || '0');
    });
    form.append('periodLabel', cycle.label);
    const run = await api<ValidationRun>('/validation-runs/upload', { method: 'POST', token, body: form, raw: true });
    setActiveRun(run);
    await load();
  }

  async function confirmHolidays() {
    if (!activeRun) return;
    const dates = activeRun.holidays.filter((holiday) => holiday.confirmed).map((holiday) => holiday.date);
    const run = await api<ValidationRun>(`/validation-runs/${activeRun.id}/confirm-holidays`, {
      method: 'POST',
      token,
      body: JSON.stringify({ dates })
    });
    setActiveRun(run);
    await load();
  }

  async function finalizePeriod() {
    await api('/periods/finalize', {
      method: 'POST',
      token,
      body: JSON.stringify({ label: cycle.label, startDate: cycle.start, endDate: cycle.end })
    });
    await load();
  }

  async function deleteMismatch(id: number) {
    await api(`/mismatches/${id}`, { method: 'DELETE', token });
    await load();
  }

  async function downloadExport(format: 'csv' | 'xlsx') {
    if (!activeRun) return;
    const response = await fetch(`${apiBase}/exports/validation-runs/${activeRun.id}.${format}`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!response.ok) throw new Error(await response.text());
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `validation-${activeRun.id}.${format}`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  }

  const pendingLeave = leaveRequests.filter((request) => request.status === 'PENDING');
  const pendingWfh = wfhRequests.filter((request) => request.status === 'PENDING');
  const workDays = entries.filter((entry) => entry.type === 'WORK').length;

  return (
    <>
      <Topbar title={`Manager · ${cycle.label}`} onRefresh={load} />
      <section className="metrics">
        <Metric icon={<UserRound />} label="Employees" value={team.length} />
        <Metric icon={<AlertTriangle />} label="Mismatches" value={mismatches.length} />
        <Metric icon={<Bell />} label="Pending" value={pendingLeave.length + pendingWfh.length} />
        <Metric icon={<CalendarCheck />} label="Work days" value={workDays} />
      </section>

      <section className="toolbar">
        <label>Start<input type="date" value={cycle.start} onChange={(e) => setCycle({ ...cycle, start: e.target.value })} /></label>
        <label>End<input type="date" value={cycle.end} onChange={(e) => setCycle({ ...cycle, end: e.target.value })} /></label>
        <label>Label<input value={cycle.label} onChange={(e) => setCycle({ ...cycle, label: e.target.value })} /></label>
        <button className="primary" onClick={finalizePeriod}><ShieldCheck size={16} /> Finalize</button>
      </section>
      {message && <div className="error">{message}</div>}

      <section className="grid two">
        <div className="panel">
          <PanelTitle icon={<UserRound />} title="Team" />
          <div className="teamList">
            {team.map((member) => (
              <button key={member.user.id} className={cls('teamRow', selectedEmployee === member.user.id && 'active')} onClick={() => setSelectedEmployee(member.user.id)}>
                <span>
                  <strong>{member.user.name}</strong>
                  <small>{member.user.email}</small>
                </span>
                <b className={member.activeMismatchCount ? 'pill danger' : 'pill ok'}>{member.activeMismatchCount}</b>
              </button>
            ))}
          </div>
        </div>

        <div className="panel">
          <PanelTitle icon={<Eye />} title="Employee days" />
          <div className="calendarGrid compact">
            {entries.map((entry) => (
              <div key={entry.id} className={cls('dayTile', entry.type === 'LEAVE' && 'off', entry.location === 'WFH' && entry.type === 'WORK' && 'remote')}>
                <strong>{dayLabel(entry.date)}</strong>
                <span>{entry.type}</span>
                <small>{entry.type === 'WORK' ? entry.location : entry.reasonCode ?? entry.source}</small>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="grid two">
        <RequestApprovalTable title="Leave approvals" rows={pendingLeave} kind="leave" onDecide={decide} />
        <RequestApprovalTable title="WFH approvals" rows={pendingWfh} kind="wfh" onDecide={decide} />
      </section>

      <section className="grid two">
        <form className="panel formPanel" onSubmit={upload}>
          <PanelTitle icon={<Upload />} title="Excel validation" />
          <label>
            Files
            <input type="file" accept=".xlsx,.xls" multiple onChange={(e) => setFiles(Array.from(e.target.files ?? []))} />
          </label>
          {files.map((file) => (
            <label key={file.name}>
              {file.name}
              <select value={fileEmployeeIds[file.name] ?? ''} onChange={(e) => setFileEmployeeIds({ ...fileEmployeeIds, [file.name]: e.target.value })}>
                <option value="">Auto-match or select</option>
                {team.map((member) => (
                  <option key={member.user.id} value={member.user.id}>
                    {member.user.name}
                  </option>
                ))}
              </select>
            </label>
          ))}
          <button className="primary" disabled={!files.length}><FileSpreadsheet size={16} /> Verify</button>
        </form>

        <div className="panel">
          <PanelTitle icon={<FileSpreadsheet />} title="Validation runs" />
          <div className="runList">
            {runs.map((run) => (
              <button key={run.id} className="runRow" onClick={() => setActiveRun(run)}>
                <span>
                  <strong>{run.periodLabel}</strong>
                  <small>{run.status}</small>
                </span>
                <b className={run.mismatches.length ? 'pill danger' : 'pill ok'}>{run.mismatches.length}</b>
              </button>
            ))}
          </div>
        </div>
      </section>

      {activeRun && (
        <section className="panel">
          <PanelTitle icon={<ShieldCheck />} title={`Run ${activeRun.id} · ${activeRun.periodLabel}`} />
          {activeRun.holidays.length > 0 && activeRun.status === 'NEEDS_HOLIDAY_CONFIRMATION' && (
            <div className="holidayStrip">
              {activeRun.holidays.map((holiday) => (
                <label key={holiday.id} className="checkChip">
                  <input
                    type="checkbox"
                    checked={holiday.confirmed}
                    onChange={(e) =>
                      setActiveRun({
                        ...activeRun,
                        holidays: activeRun.holidays.map((item) => (item.id === holiday.id ? { ...item, confirmed: e.target.checked } : item))
                      })
                    }
                  />
                  {dayLabel(holiday.date)}
                </label>
              ))}
              <button className="primary" onClick={confirmHolidays}><Check size={16} /> Confirm CH</button>
            </div>
          )}
          {activeRun.warnings && <pre className="warnings">{activeRun.warnings}</pre>}
          <div className="exports">
            <button className="iconText ghost" onClick={() => downloadExport('csv')}><Download size={16} /> CSV</button>
            <button className="iconText ghost" onClick={() => downloadExport('xlsx')}><Download size={16} /> XLSX</button>
          </div>
        </section>
      )}

      <section className="panel">
        <PanelTitle icon={<AlertTriangle />} title="Mismatch tiles" />
        <div className="mismatchGrid">
          {mismatches.map((mismatch) => (
            <article className="mismatchTile" key={mismatch.id}>
              <button className="iconBtn" title="Delete mismatch" onClick={() => deleteMismatch(mismatch.id)}>
                <X size={15} />
              </button>
              <strong>{mismatch.employeeName} mismatch detected</strong>
              <p>{dayLabel(mismatch.date)} → Excel: {mismatch.excelValue}, System: {mismatch.systemValue}</p>
              <small>{mismatch.field}</small>
            </article>
          ))}
        </div>
      </section>

      <section className="panel">
        <PanelTitle icon={<ShieldCheck />} title="Finalized periods" />
        <div className="periodList">
          {periods.map((period) => (
            <span className="periodChip" key={period.id}>{period.label} · {period.status}</span>
          ))}
        </div>
      </section>
    </>
  );
}

function DateRange<T extends { startDate: string; endDate: string }>({ form, setForm }: { form: T; setForm: (value: T) => void }) {
  return (
    <div className="rowFields">
      <label>Start<input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} /></label>
      <label>End<input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} /></label>
    </div>
  );
}

function RequestTable({ title, rows, type }: { title: string; rows: Array<LeaveRequest | WfhRequest>; type: 'leave' | 'wfh' }) {
  return (
    <div className="panel">
      <PanelTitle icon={type === 'leave' ? <CalendarCheck /> : <Home />} title={title} />
      <div className="table">
        {rows.map((row) => (
          <div className="tableRow" key={`${type}-${row.id}`}>
            <span>{dayLabel(row.date)}</span>
            <span>{type === 'leave' ? (row as LeaveRequest).leaveType : (row as WfhRequest).reason ?? 'WFH'}</span>
            <b className={cls('pill', row.status === 'APPROVED' && 'ok', row.status === 'REJECTED' && 'danger')}>{row.status}</b>
          </div>
        ))}
      </div>
    </div>
  );
}

function RequestApprovalTable({
  title,
  rows,
  kind,
  onDecide
}: {
  title: string;
  rows: Array<LeaveRequest | WfhRequest>;
  kind: 'leave' | 'wfh';
  onDecide: (kind: 'leave' | 'wfh', id: number, action: 'approve' | 'reject') => void;
}) {
  return (
    <div className="panel">
      <PanelTitle icon={kind === 'leave' ? <CalendarCheck /> : <Home />} title={title} />
      <div className="table">
        {rows.map((row) => (
          <div className="tableRow actionRow" key={`${kind}-${row.id}`}>
            <span><strong>{row.employeeName}</strong><small>{dayLabel(row.date)}</small></span>
            <span>{kind === 'leave' ? (row as LeaveRequest).leaveType : (row as WfhRequest).reason ?? 'WFH'}</span>
            <button className="iconBtn approve" title="Approve" onClick={() => onDecide(kind, row.id, 'approve')}><Check size={15} /></button>
            <button className="iconBtn reject" title="Reject" onClick={() => onDecide(kind, row.id, 'reject')}><X size={15} /></button>
          </div>
        ))}
      </div>
    </div>
  );
}

function Topbar({ title, onRefresh }: { title: string; onRefresh: () => void }) {
  return (
    <header className="topbar">
      <h1>{title}</h1>
      <button className="iconText ghost" onClick={() => onRefresh()} title="Refresh"><RefreshCw size={16} /> Refresh</button>
    </header>
  );
}

function PanelTitle({ icon, title }: { icon: React.ReactNode; title: string }) {
  return (
    <div className="panelTitle">
      {icon}
      <h2>{title}</h2>
    </div>
  );
}

function Metric({ icon, label, value }: { icon: React.ReactNode; label: string; value: number }) {
  return (
    <div className="metric">
      {icon}
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

async function api<T>(path: string, options: RequestInit & { token?: string; raw?: boolean } = {}): Promise<T> {
  const headers = new Headers(options.headers);
  if (!options.raw) headers.set('Content-Type', 'application/json');
  if (options.token) headers.set('Authorization', `Bearer ${options.token}`);
  const response = await fetch(apiBase + path, { ...options, headers });
  if (!response.ok) {
    const text = await response.text();
    throw new Error(text || response.statusText);
  }
  if (response.status === 204 || response.headers.get('content-length') === '0') {
    return undefined as T;
  }
  return response.json();
}

createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
