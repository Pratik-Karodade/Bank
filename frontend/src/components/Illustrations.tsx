/** Inline SVG artwork (no external image files) used to give the app a friendly, colourful feel. */

export function Logo({ size = 34 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true">
      <defs>
        <linearGradient id="lg" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#ff9f43" /><stop offset="1" stopColor="#ee5a6f" />
        </linearGradient>
      </defs>
      <circle cx="24" cy="24" r="22" fill="url(#lg)" />
      <path d="M10 20 24 10l14 10v2H10z" fill="#fff" />
      <rect x="13" y="24" width="4" height="10" rx="1" fill="#fff" />
      <rect x="22" y="24" width="4" height="10" rx="1" fill="#fff" />
      <rect x="31" y="24" width="4" height="10" rx="1" fill="#fff" />
      <rect x="10" y="36" width="28" height="3" rx="1.5" fill="#fff" />
    </svg>
  );
}

/** Happy savings scene: piggy bank, coins, a growing plant, sun and hills. */
export function HeroIllustration() {
  return (
    <svg viewBox="0 0 400 300" role="img" aria-label="A smiling piggy bank saving coins next to a growing plant" className="hero-art">
      <defs>
        <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#8ec5fc" /><stop offset="1" stopColor="#e0f7fa" />
        </linearGradient>
      </defs>
      <rect width="400" height="300" rx="24" fill="url(#sky)" />
      <circle cx="320" cy="62" r="34" fill="#ffd93d" /><circle cx="320" cy="62" r="46" fill="#ffd93d" opacity=".25" />
      <g fill="#fff" opacity=".9"><ellipse cx="80" cy="60" rx="38" ry="14" /><ellipse cx="105" cy="50" rx="26" ry="14" />
        <ellipse cx="250" cy="100" rx="30" ry="10" /></g>
      <path d="M0 240 Q100 190 200 235 T400 220 V300 H0z" fill="#7bd88f" />
      <path d="M0 265 Q120 225 230 262 T400 250 V300 H0z" fill="#4cc38a" />
      {/* plant */}
      <rect x="318" y="205" width="6" height="45" fill="#2e8b57" />
      <path d="M321 215 Q290 200 292 176 Q318 180 321 215z" fill="#3ddc84" />
      <path d="M321 205 Q352 192 350 166 Q324 170 321 205z" fill="#2ecc71" />
      <circle cx="321" cy="160" r="9" fill="#ff7eb6" /><circle cx="321" cy="160" r="4" fill="#ffd93d" />
      {/* piggy bank */}
      <ellipse cx="170" cy="215" rx="82" ry="10" fill="#000" opacity=".12" />
      <rect x="112" y="200" width="16" height="30" rx="6" fill="#f06292" /><rect x="198" y="200" width="16" height="30" rx="6" fill="#f06292" />
      <ellipse cx="165" cy="170" rx="78" ry="58" fill="#ff8ab3" />
      <circle cx="232" cy="150" r="26" fill="#ff8ab3" />
      <ellipse cx="252" cy="158" rx="16" ry="12" fill="#f06292" />
      <circle cx="248" cy="158" r="2.5" fill="#8e1b4a" /><circle cx="257" cy="158" r="2.5" fill="#8e1b4a" />
      <path d="M215 128 L222 108 L236 126z" fill="#f06292" />
      <circle cx="232" cy="144" r="5" fill="#fff" /><circle cx="233" cy="144" r="2.5" fill="#333" />
      <path d="M226 166 Q236 174 246 166" stroke="#8e1b4a" strokeWidth="2.5" fill="none" strokeLinecap="round" />
      <rect x="140" y="118" width="46" height="8" rx="4" fill="#c2185b" />
      <path d="M92 165 q-22 -6 -14 -26" stroke="#f06292" strokeWidth="6" fill="none" strokeLinecap="round" />
      <circle cx="132" cy="165" r="9" fill="#ff5c93" opacity=".6" />
      {/* coins */}
      <g>
        <circle cx="163" cy="78" r="17" fill="#ffc83d" stroke="#e6a100" strokeWidth="3" />
        <text x="163" y="85" textAnchor="middle" fontSize="20" fontWeight="700" fill="#b37400">£</text>
        <circle cx="120" cy="104" r="11" fill="#ffd966" stroke="#e6a100" strokeWidth="2.5" />
        <circle cx="205" cy="96" r="9" fill="#ffd966" stroke="#e6a100" strokeWidth="2.5" />
        <circle cx="58" cy="232" r="13" fill="#ffc83d" stroke="#e6a100" strokeWidth="3" />
        <circle cx="76" cy="244" r="13" fill="#ffd966" stroke="#e6a100" strokeWidth="3" />
      </g>
    </svg>
  );
}

export type IconKind = "wallet" | "transfer" | "card" | "loan" | "people" | "statement" | "profile" | "chat" | "history";
const ICONS: Record<IconKind, { bg: string; node: React.ReactNode }> = {
  wallet: { bg: "linear-gradient(135deg,#43cea2,#185a9d)", node: <><rect x="6" y="12" width="36" height="26" rx="5" fill="#fff" /><rect x="28" y="20" width="14" height="10" rx="4" fill="#ffd93d" /><circle cx="34" cy="25" r="2" fill="#b37400" /></> },
  transfer: { bg: "linear-gradient(135deg,#fc5c7d,#6a82fb)", node: <><path d="M8 18h26l-7-7M40 30H14l7 7" stroke="#fff" strokeWidth="4" fill="none" strokeLinecap="round" strokeLinejoin="round" /></> },
  card: { bg: "linear-gradient(135deg,#f7971e,#ee5a6f)", node: <><rect x="6" y="12" width="36" height="24" rx="4" fill="#fff" /><rect x="6" y="18" width="36" height="5" fill="#ee5a6f" /><rect x="11" y="28" width="12" height="3" rx="1.5" fill="#f7971e" /></> },
  loan: { bg: "linear-gradient(135deg,#11998e,#38ef7d)", node: <><path d="M8 38V24l16-14 16 14v14z" fill="#fff" /><rect x="20" y="28" width="8" height="10" rx="1.5" fill="#11998e" /></> },
  people: { bg: "linear-gradient(135deg,#8e2de2,#4a00e0)", node: <><circle cx="18" cy="19" r="6" fill="#fff" /><circle cx="32" cy="21" r="5" fill="#ffd93d" /><path d="M6 38c0-8 5-12 12-12s12 4 12 12zM28 38c0-5 2-8 6-8s8 3 8 8z" fill="#fff" /></> },
  statement: { bg: "linear-gradient(135deg,#00c6ff,#0072ff)", node: <><rect x="11" y="7" width="26" height="34" rx="4" fill="#fff" /><path d="M16 17h16M16 24h16M16 31h9" stroke="#0072ff" strokeWidth="3" strokeLinecap="round" /></> },
  chat: { bg: "linear-gradient(135deg,#36d1dc,#5b86e5)", node: <><path d="M8 12h32v20H22l-9 8v-8H8z" fill="#fff" /><circle cx="17" cy="22" r="2.2" fill="#5b86e5" /><circle cx="24" cy="22" r="2.2" fill="#5b86e5" /><circle cx="31" cy="22" r="2.2" fill="#5b86e5" /></> },
  history: { bg: "linear-gradient(135deg,#ff9a9e,#8e54e9)", node: <><circle cx="24" cy="24" r="15" fill="#fff" /><path d="M24 14v10l7 4" stroke="#8e54e9" strokeWidth="3.5" fill="none" strokeLinecap="round" strokeLinejoin="round" /></> },
  profile: { bg: "linear-gradient(135deg,#f6d365,#fda085)", node: <><circle cx="24" cy="18" r="8" fill="#fff" /><path d="M8 40c0-9 7-14 16-14s16 5 16 14z" fill="#fff" /></> },
};

/** Page title with a colourful icon badge and a short friendly tagline. */
export function PageHeading({ icon, title, tagline }: { icon: IconKind; title: string; tagline?: string }) {
  const i = ICONS[icon];
  return (
    <div className="page-heading">
      <span className="icon-badge" style={{ background: i.bg }}>
        <svg viewBox="0 0 48 48" width="30" height="30" aria-hidden="true">{i.node}</svg>
      </span>
      <div><h1>{title}</h1>{tagline && <p className="tagline">{tagline}</p>}</div>
    </div>
  );
}
