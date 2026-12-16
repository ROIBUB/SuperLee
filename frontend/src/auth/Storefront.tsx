/** An illustration of a SuperLee branch: facade, awning, fruit crates and the delivery van. */
export function Storefront({ className }: { className?: string }) {
  const stripes = Array.from({ length: 12 }, (_, i) => i);
  const crate = (x: number, y: number, fruit: string) => (
    <g key={`${x}-${y}`}>
      {[0, 1, 2, 3, 4].map((i) => (
        <circle key={i} cx={x + 8 + i * 11} cy={y - (i % 2) * 4} r="7" fill={fruit} />
      ))}
      <rect x={x} y={y} width="62" height="24" rx="2" fill="#9a6a3c" />
      <path d={`M${x} ${y + 8}h62M${x} ${y + 16}h62`} stroke="#7b5029" strokeWidth="2" />
    </g>
  );
  return (
    <svg viewBox="0 0 560 380" className={className} role="img" aria-label="A SuperLee supermarket with fruit crates and a delivery van">
      <rect y="330" width="560" height="50" fill="#0b241c" />
      {/* Trees */}
      {[[60, 150, 62], [20, 200, 48], [530, 120, 58]].map(([x, y, r]) => (
        <g key={x}>
          <rect x={x - 4} y={y} width="8" height={330 - y} fill="#4b3a27" />
          <circle cx={x} cy={y} r={r} fill="#2f6a4a" />
          <circle cx={x + r / 2} cy={y + r / 3} r={r / 1.6} fill="#3d7d58" />
          <circle cx={x - r / 2} cy={y + r / 4} r={r / 2} fill="#275c40" />
        </g>
      ))}
      {/* Building */}
      <rect x="150" y="70" width="380" height="260" fill="#1c4a39" />
      <rect x="150" y="70" width="380" height="12" fill="#0f2f24" />
      <g transform="translate(250 100)">
        <g fill="none" stroke="#f3ecdc" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
          <path d="M3 16h28l-3.5 15h-21z" />
          <path d="M10 16l4.5-9M24 16l-4.5-9" />
        </g>
        <path d="M17 10c0-6 5-9 9-9 0 5-3 9-9 9z" fill="#e0855c" />
        <text x="42" y="31" fill="#f3ecdc" fontSize="36" fontWeight="600" fontFamily="'Source Serif 4 Variable', Georgia, serif">
          SuperLee
        </text>
      </g>
      {/* Windows and door */}
      <g fill="#f4d9a0" stroke="#0f2f24" strokeWidth="5">
        <rect x="172" y="196" width="96" height="112" />
        <rect x="284" y="196" width="76" height="134" />
        <rect x="376" y="196" width="134" height="112" />
      </g>
      <path d="M322 196v134M172 240h96M172 274h96M376 240h134M376 274h134" stroke="#0f2f24" strokeWidth="3" />
      {/* Awning */}
      {stripes.map((i) => (
        <path key={i} d={`M${160 + i * 30} 156h30l${i * 1.2 - 5} 34h-30z`} fill={i % 2 ? '#f3ecdc' : '#d2704a'} />
      ))}
      {stripes.map((i) => (
        <circle key={i} cx={170 + i * 31.200} cy="190" r="15.6" fill={i % 2 ? '#f3ecdc' : '#d2704a'} />
      ))}
      <rect x="156" y="150" width="368" height="10" rx="3" fill="#8f3f22" />
      {/* Fruit */}
      {[crate(378, 282, '#e8892b'), crate(446, 282, '#c2392b'), crate(388, 306, '#8fae3a'), crate(456, 306, '#e8b62b'), crate(176, 306, '#c2392b')]}
      {/* Van */}
      <g>
        <path d="M14 262h122v68H14z" fill="#f6f1e4" />
        <path d="M136 280h30l22 26v24h-52z" fill="#f6f1e4" />
        <path d="M142 286h21l15 20h-36z" fill="#2c5a6b" />
        <g fill="none" stroke="#1d5a43" strokeWidth="2.5" strokeLinejoin="round">
          <path d="M34 290h20l-2.5 11h-15z" />
          <path d="M39 290l3-6M49 290l-3-6" />
        </g>
        <text x="60" y="302" fill="#1d5a43" fontSize="17" fontWeight="600" fontFamily="'Source Serif 4 Variable', Georgia, serif">
          SuperLee
        </text>
        {[48, 154].map((x) => (
          <g key={x}>
            <circle cx={x} cy="330" r="17" fill="#161a18" />
            <circle cx={x} cy="330" r="7" fill="#b9c2bc" />
          </g>
        ))}
      </g>
    </svg>
  );
}
