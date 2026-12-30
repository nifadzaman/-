package com.example.data

object StarterTemplates {
    val all: List<StarterTemplate> = listOf(
        StarterTemplate(
            id = "starter_launch_poster",
            title = "Studio Launch",
            description = "Bold geometric poster with editable headline, subtitle & badge.",
            category = TemplateCategory.POSTER,
            defaultBgHex = "#141518",
            svgCode = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 600" width="600" height="600">
  <defs>
    <linearGradient id="bgGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#141518"/>
      <stop offset="100%" stop-color="#222633"/>
    </linearGradient>
    <linearGradient id="accentGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#FF6E5E"/>
      <stop offset="100%" stop-color="#E84C3D"/>
    </linearGradient>
    <radialGradient id="glowGrad" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#2EC4B6" stop-opacity="0.38"/>
      <stop offset="100%" stop-color="#2EC4B6" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <rect width="600" height="600" rx="36" fill="url(#bgGrad)"/>
  <circle cx="465" cy="145" r="190" fill="url(#glowGrad)"/>
  <circle cx="465" cy="145" r="88" fill="none" stroke="#2EC4B6" stroke-width="2" stroke-opacity="0.5"/>
  <circle cx="465" cy="145" r="54" fill="#2EC4B6" fill-opacity="0.22"/>
  <rect x="48" y="48" width="166" height="40" rx="20" fill="url(#accentGrad)"/>
  <text id="badge" x="131" y="74" font-family="sans-serif" font-size="16" font-weight="bold" fill="#FFFFFF" text-anchor="middle" letter-spacing="2">NEW RELEASE</text>
  <text id="headline" x="48" y="255" font-family="sans-serif" font-size="68" font-weight="bold" fill="#F6F5F0">DESIGN</text>
  <text id="headline_line2" x="48" y="330" font-family="sans-serif" font-size="68" font-weight="bold" fill="#FF6E5E">WITHOUT</text>
  <text id="headline_line3" x="48" y="405" font-family="sans-serif" font-size="68" font-weight="bold" fill="#F6F5F0">LIMITS.</text>
  <rect x="48" y="446" width="504" height="2" fill="#343946"/>
  <text id="subtitle" x="48" y="492" font-family="sans-serif" font-size="22" fill="#A8AEBA">Vector sharpness at every resolution</text>
  <text id="footer" x="48" y="540" font-family="monospace" font-size="16" fill="#2EC4B6">VECTORSNAP  •  EDITION 01</text>
</svg>
            """.trimIndent(),
        ),
        StarterTemplate(
            id = "starter_quote_card",
            title = "Editorial Quote",
            description = "Warm cream quote card ideal for social posts and notes.",
            category = TemplateCategory.CARD,
            defaultBgHex = "#F6F5F0",
            svgCode = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 420" width="600" height="420">
  <rect width="600" height="420" rx="28" fill="#F6F5F0"/>
  <rect x="20" y="20" width="560" height="380" rx="20" fill="#FFFFFF" stroke="#E4E1DA" stroke-width="2"/>
  <circle cx="510" cy="84" r="34" fill="#FFE5E1"/>
  <path d="M498 92 L510 70 L522 92 Z" fill="#E84C3D"/>
  <text id="quote_mark" x="56" y="108" font-family="serif" font-size="76" font-weight="bold" fill="#E84C3D">“</text>
  <text id="quote_line1" x="62" y="182" font-family="serif" font-size="34" font-weight="bold" fill="#141518">Simplicity is the soul</text>
  <text id="quote_line2" x="62" y="228" font-family="serif" font-size="34" font-weight="bold" fill="#141518">of crisp design.</text>
  <rect x="62" y="274" width="64" height="4" rx="2" fill="#0F8B8D"/>
  <text id="author" x="62" y="318" font-family="sans-serif" font-size="20" font-weight="bold" fill="#141518">MAYA CHEN</text>
  <text id="role" x="62" y="346" font-family="monospace" font-size="15" fill="#636875">CREATIVE DIRECTOR</text>
</svg>
            """.trimIndent(),
        ),
        StarterTemplate(
            id = "starter_event_badge",
            title = "Summit Badge",
            description = "Clean verified pass badge with editable name and role.",
            category = TemplateCategory.BADGE,
            defaultBgHex = "TRANSPARENT",
            svgCode = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 560" width="420" height="560">
  <defs>
    <linearGradient id="topBand" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#0F8B8D"/>
      <stop offset="100%" stop-color="#3D5A80"/>
    </linearGradient>
  </defs>
  <rect x="20" y="20" width="380" height="520" rx="30" fill="#FFFFFF" stroke="#DDD9CE" stroke-width="2"/>
  <path d="M20 50 Q20 20 50 20 L370 20 Q400 20 400 50 L400 175 L20 175 Z" fill="url(#topBand)"/>
  <rect x="170" y="38" width="80" height="14" rx="7" fill="#FFFFFF" fill-opacity="0.35"/>
  <text id="event_name" x="210" y="108" font-family="sans-serif" font-size="28" font-weight="bold" fill="#FFFFFF" text-anchor="middle">CRAFT CONF</text>
  <text id="event_year" x="210" y="140" font-family="monospace" font-size="15" fill="#D6F3F1" text-anchor="middle">2027  •  SAN FRANCISCO</text>
  <circle cx="210" cy="252" r="56" fill="#FFE5E1" stroke="#E84C3D" stroke-width="3"/>
  <text id="initials" x="210" y="268" font-family="sans-serif" font-size="40" font-weight="bold" fill="#E84C3D" text-anchor="middle">AK</text>
  <text id="attendee" x="210" y="362" font-family="sans-serif" font-size="30" font-weight="bold" fill="#141518" text-anchor="middle">Alex Kim</text>
  <text id="role" x="210" y="396" font-family="sans-serif" font-size="18" fill="#5A5E68" text-anchor="middle">Product Designer</text>
  <rect x="120" y="426" width="180" height="44" rx="22" fill="#141518"/>
  <text id="tier" x="210" y="454" font-family="monospace" font-size="16" font-weight="bold" fill="#FFFFFF" text-anchor="middle">SPEAKER PASS</text>
  <text id="code" x="210" y="510" font-family="monospace" font-size="13" fill="#8C919C" text-anchor="middle">ID #VS-0482-PRO</text>
</svg>
            """.trimIndent(),
        ),
        StarterTemplate(
            id = "starter_social_promo",
            title = "Sale Banner",
            description = "Eye-catching promo graphic for social announcements.",
            category = TemplateCategory.SOCIAL,
            defaultBgHex = "#E84C3D",
            svgCode = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 360" width="640" height="360">
  <defs>
    <linearGradient id="coralGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#E84C3D"/>
      <stop offset="100%" stop-color="#B83226"/>
    </linearGradient>
  </defs>
  <rect width="640" height="360" rx="28" fill="url(#coralGrad)"/>
  <circle cx="560" cy="60" r="140" fill="#FFFFFF" fill-opacity="0.1"/>
  <circle cx="540" cy="310" r="95" fill="#141518" fill-opacity="0.18"/>
  <rect x="44" y="44" width="144" height="34" rx="17" fill="#141518"/>
  <text id="tag" x="116" y="66" font-family="monospace" font-size="13" font-weight="bold" fill="#FFFFFF" text-anchor="middle">LIMITED OFFER</text>
  <text id="discount" x="44" y="182" font-family="sans-serif" font-size="92" font-weight="bold" fill="#FFFFFF">40% OFF</text>
  <text id="desc" x="44" y="232" font-family="sans-serif" font-size="24" fill="#FFE5E1">Everything in the weekend studio drop</text>
  <rect x="44" y="268" width="210" height="48" rx="14" fill="#FFFFFF"/>
  <text id="cta" x="149" y="299" font-family="sans-serif" font-size="18" font-weight="bold" fill="#B83226" text-anchor="middle">CODE: SNAP40</text>
</svg>
            """.trimIndent(),
        ),
        StarterTemplate(
            id = "starter_app_emblem",
            title = "Brand Emblem",
            description = "Minimalist geometric monogram with customizable letter.",
            category = TemplateCategory.ICON,
            defaultBgHex = "TRANSPARENT",
            svgCode = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 320 320" width="320" height="320">
  <defs>
    <linearGradient id="iconGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#0F8B8D"/>
      <stop offset="100%" stop-color="#1D3557"/>
    </linearGradient>
  </defs>
  <rect x="24" y="24" width="272" height="272" rx="68" fill="url(#iconGrad)"/>
  <circle cx="160" cy="160" r="96" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-opacity="0.28"/>
  <circle cx="228" cy="92" r="22" fill="#E84C3D"/>
  <text id="monogram" x="160" y="198" font-family="sans-serif" font-size="124" font-weight="bold" fill="#FFFFFF" text-anchor="middle">V</text>
  <text id="wordmark" x="160" y="246" font-family="monospace" font-size="16" fill="#B3F2EC" text-anchor="middle" letter-spacing="4">STUDIO</text>
</svg>
            """.trimIndent(),
        ),
        StarterTemplate(
            id = "starter_story_card",
            title = "Weekly Recap",
            description = "Vertical highlight card ready for 9:16 photo downloads.",
            category = TemplateCategory.SOCIAL,
            defaultBgHex = "#1D3557",
            svgCode = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 640" width="400" height="640">
  <defs>
    <linearGradient id="nightSky" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#1D3557"/>
      <stop offset="100%" stop-color="#111927"/>
    </linearGradient>
  </defs>
  <rect width="400" height="640" rx="30" fill="url(#nightSky)"/>
  <circle cx="200" cy="210" r="112" fill="#E84C3D" fill-opacity="0.18"/>
  <circle cx="200" cy="210" r="76" fill="none" stroke="#2EC4B6" stroke-width="4"/>
  <text id="kicker" x="200" y="92" font-family="monospace" font-size="15" fill="#2EC4B6" text-anchor="middle" letter-spacing="3">WEEKLY RECAP</text>
  <text id="metric" x="200" y="232" font-family="sans-serif" font-size="62" font-weight="bold" fill="#FFFFFF" text-anchor="middle">24</text>
  <text id="metric_label" x="200" y="346" font-family="sans-serif" font-size="24" font-weight="bold" fill="#F6F5F0" text-anchor="middle">Graphics Shipped</text>
  <rect x="64" y="388" width="272" height="1" fill="#3D5A80"/>
  <text id="summary" x="200" y="438" font-family="sans-serif" font-size="18" fill="#B8C7DC" text-anchor="middle">Faster renders, cleaner text,</text>
  <text id="summary_line2" x="200" y="466" font-family="sans-serif" font-size="18" fill="#B8C7DC" text-anchor="middle">zero quality loss.</text>
  <rect x="112" y="520" width="176" height="44" rx="22" fill="#E84C3D"/>
  <text id="handle" x="200" y="548" font-family="monospace" font-size="14" font-weight="bold" fill="#FFFFFF" text-anchor="middle">@VECTORSNAP</text>
</svg>
            """.trimIndent(),
        ),
    )

    val defaultStarter: StarterTemplate get() = all.first()
}
