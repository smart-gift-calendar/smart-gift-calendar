import { SessionUser, UserRole } from './models';

export const MIN_PASSWORD_LENGTH = 6;
const EMAIL_PATTERN = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

export function isValidEmail(email: string): boolean {
  return EMAIL_PATTERN.test(email.trim());
}

interface StoredUser {
  id: number;
  name: string;
  email: string;
  salt: string;
  passwordHash: string;
  role: UserRole;
  createdAt: number;
}

const USERS_KEY = 'smart_gift_users_v1';
const SESSION_KEY = 'smart_gift_session_v1';

// Pure-TypeScript SHA-256 implementation for client-side salted password hashing
const SHA256_K = new Uint32Array([
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
  0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
  0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
  0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
  0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
  0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
  0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
  0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
]);

function sha256Hex(message: string): string {
  const bytes = new TextEncoder().encode(message);
  const bitLen = bytes.length * 8;
  const paddedLen = Math.ceil((bytes.length + 9) / 64) * 64;
  const padded = new Uint8Array(paddedLen);
  padded.set(bytes);
  padded[bytes.length] = 0x80;
  const view = new DataView(padded.buffer);
  view.setUint32(paddedLen - 8, Math.floor(bitLen / 0x100000000), false);
  view.setUint32(paddedLen - 4, bitLen >>> 0, false);

  const H = new Uint32Array([
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
    0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19,
  ]);
  const w = new Uint32Array(64);
  const rotr = (n: number, x: number) => (x >>> n) | (x << (32 - n));

  for (let offset = 0; offset < paddedLen; offset += 64) {
    for (let i = 0; i < 16; i++) {
      w[i] = view.getUint32(offset + i * 4, false);
    }
    for (let i = 16; i < 64; i++) {
      const s0 = rotr(7, w[i - 15]) ^ rotr(18, w[i - 15]) ^ (w[i - 15] >>> 3);
      const s1 = rotr(17, w[i - 2]) ^ rotr(19, w[i - 2]) ^ (w[i - 2] >>> 10);
      w[i] = (w[i - 16] + s0 + w[i - 7] + s1) >>> 0;
    }

    let [a, b, c, d, e, f, g, h] = H;
    for (let i = 0; i < 64; i++) {
      const S1 = rotr(6, e) ^ rotr(11, e) ^ rotr(25, e);
      const ch = (e & f) ^ (~e & g);
      const temp1 = (h + S1 + ch + SHA256_K[i] + w[i]) >>> 0;
      const S0 = rotr(2, a) ^ rotr(13, a) ^ rotr(22, a);
      const maj = (a & b) ^ (a & c) ^ (b & c);
      const temp2 = (S0 + maj) >>> 0;

      h = g;
      g = f;
      f = e;
      e = (d + temp1) >>> 0;
      d = c;
      c = b;
      b = a;
      a = (temp1 + temp2) >>> 0;
    }

    H[0] = (H[0] + a) >>> 0;
    H[1] = (H[1] + b) >>> 0;
    H[2] = (H[2] + c) >>> 0;
    H[3] = (H[3] + d) >>> 0;
    H[4] = (H[4] + e) >>> 0;
    H[5] = (H[5] + f) >>> 0;
    H[6] = (H[6] + g) >>> 0;
    H[7] = (H[7] + h) >>> 0;
  }

  return Array.from(H, (n) => n.toString(16).padStart(8, '0')).join('');
}

function legacyHashWithSalt(password: string, salt: string): string {
  const input = `${salt}:${password}`;
  let h1 = 0xdeadbeef;
  let h2 = 0x41c6ce57;
  for (let i = 0; i < input.length; i++) {
    const ch = input.charCodeAt(i);
    h1 = Math.imul(h1 ^ ch, 2654435761);
    h2 = Math.imul(h2 ^ ch, 1597334677);
  }
  h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
  h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
  return `${(h2 >>> 0).toString(16).padStart(8, '0')}${(h1 >>> 0).toString(16).padStart(8, '0')}`;
}

function hashWithSalt(password: string, salt: string): string {
  return sha256Hex(`${salt}:${password}`);
}

function verifyPassword(password: string, user: StoredUser): { valid: boolean; needsUpgrade: boolean } {
  if (user.passwordHash.length === 16) {
    return {
      valid: legacyHashWithSalt(password, user.salt) === user.passwordHash,
      needsUpgrade: true,
    };
  }
  return {
    valid: hashWithSalt(password, user.salt) === user.passwordHash,
    needsUpgrade: false,
  };
}

function generateSalt(): string {
  if (typeof crypto !== 'undefined' && crypto.getRandomValues) {
    const buf = new Uint8Array(16);
    crypto.getRandomValues(buf);
    return Array.from(buf, (b) => b.toString(16).padStart(2, '0')).join('');
  }
  return Math.random().toString(36).slice(2) + Date.now().toString(36);
}

function createSeededUsers(): StoredUser[] {
  const now = Date.now();
  const seeds: Array<{ id: number; name: string; email: string; password: string; role: UserRole }> = [
    { id: 1, name: 'admin', email: 'admin@smartgift.app', password: 'admin123', role: 'ADMIN' },
    { id: 2, name: 'user', email: 'user@smartgift.app', password: '1234', role: 'USER' },
    { id: 3, name: 'company', email: 'company@smartgift.app', password: '1234', role: 'COMPANY' },
  ];
  return seeds.map((s) => {
    const salt = generateSalt();
    return {
      id: s.id,
      name: s.name,
      email: s.email,
      salt,
      passwordHash: hashWithSalt(s.password, salt),
      role: s.role,
      createdAt: now,
    };
  });
}

function loadUsers(): StoredUser[] {
  try {
    const raw = localStorage.getItem(USERS_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as StoredUser[];
      if (Array.isArray(parsed) && parsed.length > 0) {
        return parsed;
      }
    }
  } catch {
    // Fall back to seeded users
  }
  const seeded = createSeededUsers();
  saveUsers(seeded);
  return seeded;
}

function saveUsers(users: StoredUser[]): void {
  try {
    localStorage.setItem(USERS_KEY, JSON.stringify(users));
  } catch {
    // Ignore storage quota errors
  }
}

export function getSavedSession(): SessionUser | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    if (!raw) return null;
    const saved = JSON.parse(raw) as { userId: number; role: UserRole };
    const users = loadUsers();
    const user = users.find((u) => u.id === saved.userId);
    if (!user) return null;
    return { id: user.id, name: user.name, role: user.role };
  } catch {
    return null;
  }
}

function saveSession(user: SessionUser): void {
  try {
    localStorage.setItem(SESSION_KEY, JSON.stringify({ userId: user.id, role: user.role }));
  } catch {
    // Ignore
  }
}

export function clearSession(): void {
  try {
    localStorage.removeItem(SESSION_KEY);
  } catch {
    // Ignore
  }
}

export type LoginResult =
  | { ok: true; user: SessionUser }
  | { ok: false; error: string };

export function loginUser(email: string, password: string): LoginResult {
  if (!email.trim() || !password.trim()) {
    return { ok: false, error: 'همه فیلدها را پر کنید.' };
  }
  if (!isValidEmail(email)) {
    return { ok: false, error: 'ایمیل وارد شده معتبر نیست.' };
  }

  const normalizedEmail = email.trim().toLowerCase();
  const users = loadUsers();
  const user = users.find((u) => u.email.toLowerCase() === normalizedEmail);
  if (!user) {
    return { ok: false, error: 'ایمیل یا رمز عبور اشتباه است.' };
  }

  const verified = verifyPassword(password, user);
  if (!verified.valid) {
    return { ok: false, error: 'ایمیل یا رمز عبور اشتباه است.' };
  }

  if (verified.needsUpgrade) {
    const newSalt = generateSalt();
    const upgraded = users.map((u) =>
      u.id === user.id
        ? { ...u, salt: newSalt, passwordHash: hashWithSalt(password, newSalt) }
        : u
    );
    saveUsers(upgraded);
  }

  const session: SessionUser = { id: user.id, name: user.name, role: user.role };
  saveSession(session);
  return { ok: true, user: session };
}

export type SignUpResult =
  | { ok: true; user: SessionUser }
  | { ok: false; error: string };

export function registerUser(
  name: string,
  email: string,
  password: string,
  confirmPassword: string,
  role: 'USER' | 'COMPANY' = 'USER'
): SignUpResult {
  if (!name.trim() || !email.trim() || !password.trim() || !confirmPassword.trim()) {
    return { ok: false, error: 'همه فیلدها را پر کنید.' };
  }
  if (!isValidEmail(email)) {
    return { ok: false, error: 'ایمیل وارد شده معتبر نیست.' };
  }
  if (password.length < MIN_PASSWORD_LENGTH) {
    return { ok: false, error: 'رمز عبور باید حداقل ۶ کاراکتر باشد.' };
  }
  if (password !== confirmPassword) {
    return { ok: false, error: 'رمز عبور و تکرار آن یکسان نیستند.' };
  }

  const normalizedEmail = email.trim().toLowerCase();
  const users = loadUsers();
  if (users.some((u) => u.email.toLowerCase() === normalizedEmail)) {
    return { ok: false, error: 'این ایمیل قبلاً ثبت شده است.' };
  }

  const safeRole: UserRole = role === 'COMPANY' ? 'COMPANY' : 'USER';
  const salt = generateSalt();
  const nextId = users.reduce((max, u) => Math.max(max, u.id), 0) + 1;
  const newUser: StoredUser = {
    id: nextId,
    name: name.trim(),
    email: normalizedEmail,
    salt,
    passwordHash: hashWithSalt(password, salt),
    role: safeRole,
    createdAt: Date.now(),
  };

  saveUsers([...users, newUser]);
  const session: SessionUser = { id: newUser.id, name: newUser.name, role: safeRole };
  saveSession(session);
  return { ok: true, user: session };
}
