(function () {
  "use strict";

  const API = "/cgi-bin/netglass";

  const I18N = {
    ar: {
      p_hour: "آخر ساعة",
      p_day: "اليوم",
      p_week: "7 أيام",
      p_month: "الشهر (يومي)",
      p_quarter: "3 أشهر (90 يوم)",
      p_custom: "فترة مخصصة (Custom)",
      p_nlbw: "إجمالي الشهر (الكامل)",
      cancel: "إلغاء",
      ok: "موافق",
      all_nets: "كل الشبكات",
      download: "تحميل",
      upload: "رفع",
      devices_title: "الأجهزة",
      wifi_ssids: "شبكات الواي فاي (SSIDs)",
      lan_groups: "الشبكات الفرعية (LAN)",
      wan_uplinks: "خطوط الإنترنت (WAN)",
      live_dl: "سرعة التحميل الآن",
      live_ul: "سرعة الرفع الآن",
      live_graph_title: "حركة البيانات المباشرة",
      online_now: "الأجهزة المتصلة الآن",
      storage_title: "التخزين وحفظ السجلات",
      usb_note: "يتم حفظ السجلات في الذاكرة المؤقتة ومزامنتها كل 30 دقيقة لحماية ذاكرة الراوتر. عند توصيل فلاشة USB بمنفذ الراوتر، سيتعرف عليها NetGlass تلقائياً ويحفظ التاريخ عليها.",
      save_now: "حفظ السجل الآن",
      export_csv: "تصدير CSV",
      prefs_title: "التفضيلات",
      language: "اللغة / Language",
      open_luci: "إعدادات راوتر OpenWrt (LuCI)",
      open_btn: "فتح ↗",
      install_app_title: "تثبيت كتطبيق على الهاتف",
      install_app_desc: "من قائمة المتصفح (⋮) اختر «إضافة إلى الشاشة الرئيسية» ليظهر NetGlass كأيقونة تطبيق مستقل على هاتفك.",
      nav_usage: "الاستهلاك",
      nav_networks: "الشبكات",
      nav_live: "مباشر",
      nav_settings: "الإعدادات",
      view_month_btn: "عرض إجمالي الشهر",
      hint_started: "بدأ التسجيل الساعي للتو — لديك {total} مسجّلة هذا الشهر",
      no_devices: "لا توجد بيانات استهلاك في هذه الفترة بعد",
      online: "متصل الآن",
      offline: "غير متصل",
      by_ssid: "الاستهلاك حسب شبكة الواي فاي / الشبكة",
      by_proto: "البروتوكولات والخدمات (هذا الشهر)",
      rename_title: "تسمية الجهاز وتخصيص الأيقونة",
      rename_placeholder: "مثال: جوال أحمد، تلفاز الصالة...",
      save: "حفظ",
      saved: "تم الحفظ بنجاح",
      flushed: "تم حفظ السجلات على الذاكرة الدائمة",
      connected_cnt: "متصل",
      storage_flash: "ذاكرة الراوتر الداخلية (Flash)",
      storage_usb: "فلاشة USB خارجية",
      free_space: "متاح",
      search_ph: "ابحث باسم الجهاز، IP، MAC أو الشبكة...",
      this_month_full: "الشهر الحالي (nlbwmon)",
      last_60m: "آخر 60 دقيقة",
      last_7d: "آخر 7 أيام حتى ",
      last_90d: "آخر 90 يوم حتى ",
      refresh_rate: "معدل التحديث التلقائي",
      ref_1s: "كل ثانية (1s)",
      ref_3s: "كل 3 ثواني (3s)",
      ref_5s: "كل 5 ثواني (5s)",
      ref_10s: "كل 10 ثواني (10s)",
      ref_off: "إيقاف",
      ref_toast_on: "التحديث التلقائي: كل {s} ث",
      ref_toast_off: "تم إيقاف التحديث التلقائي",
      nav_rules: "التحكم",
      hide_router_macs: "إخفاء عناوين الراوتر الداخلية",
      rules_tip: "لإضافة قاعدة تحكم (حجب، تحديد سرعة، حد استهلاك، أو جدولة وقت)، اضغط على أي جهاز في تبويب «الاستهلاك».",
      active_rules_title: "قواعد التحكم النشطة",
      rand_mac: "MAC عشوائي",
      blocked_badge: "🚫 محجوب",
      apps_blocked_badge: "🛡️ تطبيقات محجوبة",
      ctrl_title: "🎛️ التحكم بالجهاز (الحجب • السرعة • الحصة • الوقت)",
      ctrl_net_label: "الشبكة المستهدفة:",
      tab_block: "🚫 الحجب",
      tab_speed: "⚡ السرعة",
      tab_quota: "📊 الحصة",
      tab_schedule: "⏰ الوقت",
      fw_title: "🛡️ حجب الإنترنت والتطبيقات والمواقع",
      fw_net_label: "اختر الشبكة لتطبيق القاعدة عليها:",
      block_net_btn: "🚫 حجب الإنترنت بالكامل عن هذا الجهاز",
      apps_block_title: "أو اختر التطبيقات / المواقع المراد حجبها:",
      custom_dom_ph: "مواقع مخصصة (مثال: reddit.com, twitch.tv)",
      apply_apps_btn: "تطبيق حجب التطبيقات والمواقع",
      dl_limit: "حد التحميل (Download)",
      ul_limit: "حد الرفع (Upload)",
      speed_hint: "اتركه فارغاً أو 0 لعدم تقييد ذلك الاتجاه.",
      speed_presets: "سرعات سريعة (تحميل / رفع):",
      apply_speed_btn: "⚡ تطبيق حد السرعة",
      invalid_speed: "أدخل سرعة تحميل أو رفع أكبر من 0",
      quota_period: "فترة الحد",
      q_day: "يومي",
      q_week: "أسبوعي (7 أيام)",
      q_month: "شهري",
      quota_limit: "الحد الأقصى للاستهلاك",
      on_exceed: "عند تجاوز الحد",
      exceed_block: "🚫 حجب الإنترنت تلقائياً",
      exceed_throttle: "⚡ تخفيض السرعة تلقائياً",
      throttle_speed: "السرعة بعد التجاوز",
      apply_quota_btn: "📊 تطبيق حد الاستهلاك",
      invalid_quota: "أدخل حد استهلاك صالحاً أكبر من 0",
      sched_start: "بداية الحجب (من)",
      sched_end: "نهاية الحجب (إلى)",
      sched_hint: "يدعم الفترات الليلية مثل 23:00 إلى 06:00 (وضع النوم).",
      apply_sched_btn: "⏰ تطبيق جدولة الوقت",
      invalid_sched: "اختر وقت بداية ونهاية مختلفين",
      kick_btn: "⚡ فصل الآن",
      kicked_ok: "تم فصل الجهاز من الواي فاي مؤقتاً (10 ثوانٍ)",
      kick_offline: "الجهاز غير متصل بالواي فاي حالياً",
      alerts_title: "🔔 مركز التنبيهات",
      clear_all: "مسح الكل",
      no_alerts: "لا توجد تنبيهات حالياً — كل شيء طبيعي ✅",
      alerts_cleared: "تم مسح جميع التنبيهات",
      al_new_device: "جهاز جديد اتصل بالشبكة",
      al_quota_exceeded: "تجاوز حد الاستهلاك",
      al_schedule_active: "بدء فترة الحجب المجدول",
      al_random_mac_kicked: "طرد جهاز MAC عشوائي",
      rm_guard_title: "منع MAC العشوائي (طرد دائم من الواي فاي)",
      rm_guard_desc: "يرفض ويطرد تلقائياً أي جهاز يتصل بعنوان MAC عشوائي/خاص حتى يبدّل هاتفه إلى MAC الحقيقي.",
      rm_guard_on: "مفعّل 🚫",
      rm_guard_off: "متوقف",
      rm_guard_online: "متصل عشوائي الآن",
      rm_guard_kicked: "مطرود",
      rm_guard_saved_on: "تم تفعيل طرد MAC العشوائي بنجاح",
      rm_guard_saved_off: "تم إيقاف منع MAC العشوائي",
      rm_guard_confirm: "يوجد حالياً {n} جهاز متصل بـ MAC عشوائي ({list}). سيتم طردها من الواي فاي فوراً — هل تريد المتابعة؟",
      al_low_storage: "تحذير: مساحة ذاكرة الراوتر ممتلئة تقريباً — يُنصح بتركيب فلاشة USB",
      quota_exceeded_lbl: "تجاوز الحد",
      sched_enforced_lbl: "محجوب الآن",
      sched_waiting_lbl: "مجدول",
      merge_title: "🔗 عناوين MAC ودمج الأجهزة",
      merge_select_ph: "اختر جهازاً لدمج هذا الجهاز معه...",
      merge_btn: "دمج",
      unmerge_btn: "فك الدمج",
      no_rules: "لا توجد قواعد تحكم حالياً",
      rule_active: "مفعّل",
      rule_paused: "متوقف",
      delete_btn: "حذف",
      rule_saved: "تم حفظ وتطبيق القاعدة بنجاح ✅",
      rule_toggled: "تم تحديث حالة القاعدة",
      rule_deleted: "تم حذف القاعدة",
      merged_ok: "تم دمج الأجهزة بنجاح",
      unmerged_ok: "تم فك دمج الـ MAC",
      select_apps_first: "اختر تطبيقاً أو اكتب موقعاً أولاً",
      full_internet_block: "حجب الإنترنت بالكامل",
      on_txt: "مفعّل",
      off_txt: "معطّل",
      theme_title: "المظهر / Theme",
      add_rule_btn: "＋ إضافة قاعدة تحكم",
      add_rule_title: "＋ إضافة قاعدة تحكم (متعددة الأجهزة)",
      rules_tip_multi: "طبّق قاعدة تحكم على جهاز واحد أو عدة أجهزة دفعة واحدة، أو اضغط على أي جهاز في «الاستهلاك».",
      select_devices: "اختر الأجهزة",
      select_all: "تحديد الكل",
      clear_sel: "مسح",
      selected_count: "محدد: {n}",
      bulk_search_ph: "ابحث باسم الجهاز أو IP أو MAC...",
      rule_name_opt: "اسم القاعدة (اختياري)",
      rule_name_ph: "مثال: أجهزة الأطفال، حجب ليلي...",
      rule_type_lbl: "نوع القاعدة",
      apply_rule_btn: "تطبيق القاعدة على {n} جهاز",
      apply_rule_empty: "تطبيق القاعدة",
      select_device_first: "اختر جهازًا واحدًا على الأقل أولًا",
      t_internet: "🚫 إنترنت",
      t_apps: "📱 تطبيقات",
      t_speed: "⚡ سرعة",
      t_quota: "📊 حصة",
      t_sched: "⏰ وقت",
      block_net_desc: "سيتم قطع الإنترنت بالكامل عن جميع الأجهزة المحددة على الشبكة المختارة.",
    },
    en: {
      p_hour: "Last Hour",
      p_day: "Day",
      p_week: "7 Days",
      p_month: "Month (Daily)",
      p_quarter: "3 Months (90d)",
      p_custom: "Custom",
      p_nlbw: "Full Month (nlbwmon)",
      cancel: "CANCEL",
      ok: "OK",
      all_nets: "All Networks",
      download: "Download",
      upload: "Upload",
      devices_title: "Devices",
      wifi_ssids: "Wi-Fi Networks (SSIDs)",
      lan_groups: "Subnets / LAN Groups",
      wan_uplinks: "Internet Uplinks (WAN)",
      live_dl: "Live Download",
      live_ul: "Live Upload",
      live_graph_title: "Live Traffic Graph",
      online_now: "Currently Online",
      storage_title: "Storage & Persistence",
      usb_note: "History is buffered in RAM and synced every 30 min to protect router flash. Plug in any USB drive and NetGlass will automatically use it for long-term history.",
      save_now: "Save History Now",
      export_csv: "Export CSV",
      prefs_title: "Preferences",
      language: "Language / اللغة",
      open_luci: "OpenWrt Router Admin (LuCI)",
      open_btn: "Open ↗",
      install_app_title: "Install as Phone App",
      install_app_desc: "Open browser menu (⋮) and tap 'Add to Home screen' to launch NetGlass full-screen like a native app.",
      nav_usage: "Usage",
      nav_networks: "Networks",
      nav_live: "Live",
      nav_settings: "Settings",
      view_month_btn: "View Full Month",
      hint_started: "Hourly tracking just started — {total} already tracked this month",
      no_devices: "No traffic recorded for this period yet",
      online: "Online",
      offline: "Offline",
      by_ssid: "Usage by Wi-Fi SSID / Network",
      by_proto: "Protocols & Services (This Month)",
      rename_title: "Rename Device & Icon",
      rename_placeholder: "e.g. Living Room TV, My Phone...",
      save: "Save",
      saved: "Saved successfully",
      flushed: "History synced to persistent storage",
      connected_cnt: "online",
      storage_flash: "Router Internal Flash",
      storage_usb: "External USB Drive",
      free_space: "free",
      search_ph: "Search device name, IP, MAC or SSID...",
      this_month_full: "Current Month (nlbwmon)",
      last_60m: "Last 60 Minutes",
      last_7d: "7 Days ending ",
      last_90d: "90 Days ending ",
      refresh_rate: "Auto-Refresh Interval",
      ref_1s: "Every 1 second (1s)",
      ref_3s: "Every 3 seconds (3s)",
      ref_5s: "Every 5 seconds (5s)",
      ref_10s: "Every 10 seconds (10s)",
      ref_off: "Off",
      ref_toast_on: "Auto-refresh: every {s}s",
      ref_toast_off: "Auto-refresh paused",
      nav_rules: "Control",
      hide_router_macs: "Hide Router Internal MACs",
      rules_tip: "To add a control rule (block, speed limit, data quota, or time schedule), tap any device in Usage.",
      active_rules_title: "Active Control Rules",
      rand_mac: "Rand MAC",
      blocked_badge: "🚫 Blocked",
      apps_blocked_badge: "🛡️ Apps Blocked",
      ctrl_title: "🎛️ Device Control (Block • Speed • Quota • Time)",
      ctrl_net_label: "Target Network:",
      tab_block: "🚫 Block",
      tab_speed: "⚡ Speed",
      tab_quota: "📊 Quota",
      tab_schedule: "⏰ Time",
      fw_title: "🛡️ Block Internet, Apps & Websites",
      fw_net_label: "Apply rule on network:",
      block_net_btn: "🚫 Block Full Internet for This Device",
      apps_block_title: "Or select Apps / Websites to block:",
      custom_dom_ph: "Custom domains (e.g. reddit.com, twitch.tv)",
      apply_apps_btn: "Apply App & Website Block",
      dl_limit: "Download Limit",
      ul_limit: "Upload Limit",
      speed_hint: "Leave empty or 0 for unlimited in that direction.",
      speed_presets: "Quick Presets (DL / UL):",
      apply_speed_btn: "⚡ Apply Speed Limit",
      invalid_speed: "Enter a download or upload speed > 0",
      quota_period: "Quota Period",
      q_day: "Daily",
      q_week: "Weekly (7d)",
      q_month: "Monthly",
      quota_limit: "Data Limit",
      on_exceed: "When Exceeded",
      exceed_block: "🚫 Auto-Block Internet",
      exceed_throttle: "⚡ Auto-Throttle Speed",
      throttle_speed: "Throttle Speed",
      apply_quota_btn: "📊 Apply Data Quota",
      invalid_quota: "Enter a valid data limit > 0",
      sched_start: "Block Start (From)",
      sched_end: "Block End (To)",
      sched_hint: "Supports overnight windows like 23:00 to 06:00 (Bedtime mode).",
      apply_sched_btn: "⏰ Apply Time Schedule",
      invalid_sched: "Select different start and end times",
      kick_btn: "⚡ Kick Wi-Fi",
      kicked_ok: "Device disconnected from Wi-Fi (10s)",
      kick_offline: "Device is not currently online on Wi-Fi",
      alerts_title: "🔔 Alerts Center",
      clear_all: "Clear All",
      no_alerts: "No alerts yet — all clear ✅",
      alerts_cleared: "All alerts cleared",
      al_new_device: "New device joined network",
      al_quota_exceeded: "Data quota exceeded",
      al_schedule_active: "Scheduled block activated",
      al_random_mac_kicked: "Randomized MAC kicked",
      rm_guard_title: "Block Randomized MACs (Permanent Wi-Fi Kick)",
      rm_guard_desc: "Automatically rejects & kicks any Wi-Fi client using a Private/Randomized MAC until it uses its real hardware MAC.",
      rm_guard_on: "Active 🚫",
      rm_guard_off: "Off",
      rm_guard_online: "random MAC online",
      rm_guard_kicked: "kicked",
      rm_guard_saved_on: "Randomized MAC Wi-Fi guard enabled",
      rm_guard_saved_off: "Randomized MAC Wi-Fi guard disabled",
      rm_guard_confirm: "{n} device(s) currently connected with a randomized MAC ({list}) will be kicked immediately. Continue?",
      al_low_storage: "Warning: Router flash storage nearly full — consider plugging in a USB drive",
      quota_exceeded_lbl: "Exceeded",
      sched_enforced_lbl: "Blocking now",
      sched_waiting_lbl: "Scheduled",
      merge_title: "🔗 MAC Addresses & Device Merge",
      merge_select_ph: "Merge this device into another device...",
      merge_btn: "Merge",
      unmerge_btn: "Unmerge",
      no_rules: "No control rules configured yet",
      rule_active: "Active",
      rule_paused: "Paused",
      delete_btn: "Delete",
      rule_saved: "Control rule applied ✅",
      rule_toggled: "Rule status updated",
      rule_deleted: "Rule removed",
      merged_ok: "Devices merged successfully",
      unmerged_ok: "MAC unmerged",
      select_apps_first: "Select an app or enter a domain first",
      full_internet_block: "Full Internet Block",
      on_txt: "On",
      off_txt: "Off",
      theme_title: "Theme / المظهر",
      add_rule_btn: "＋ Add Control Rule",
      add_rule_title: "＋ Add Control Rule (Multi-Device)",
      rules_tip_multi: "Apply one rule to multiple devices at once, or tap any device in Usage.",
      select_devices: "Select Devices",
      select_all: "Select All",
      clear_sel: "Clear",
      selected_count: "Selected: {n}",
      bulk_search_ph: "Search device name, IP or MAC...",
      rule_name_opt: "Rule Label (Optional)",
      rule_name_ph: "e.g. Kids Devices, Night Block...",
      rule_type_lbl: "Rule Type",
      apply_rule_btn: "Apply Rule to {n} Device(s)",
      apply_rule_empty: "Apply Rule",
      select_device_first: "Select at least one device first",
      t_internet: "🚫 Internet",
      t_apps: "📱 Apps",
      t_speed: "⚡ Speed",
      t_quota: "📊 Quota",
      t_sched: "⏰ Time",
      block_net_desc: "All selected devices will lose internet access on the chosen network.",
    }
  };

  const ICONS = {
    phone: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="6" y="2" width="12" height="20" rx="2.5"/><line x1="12" y1="18" x2="12.01" y2="18" stroke-width="2.5" stroke-linecap="round"/></svg>',
    laptop: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="12" rx="2"/><line x1="2" y1="20" x2="22" y2="20" stroke-linecap="round"/></svg>',
    tv: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="4" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21" stroke-linecap="round"/><line x1="12" y1="18" x2="12" y2="21"/></svg>',
    iot: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="5" y="5" width="14" height="14" rx="3"/><circle cx="12" cy="12" r="2.5"/><path d="M9 2v3M15 2v3M9 19v3M15 19v3M2 9h3M2 15h3M19 9h3M19 15h3"/></svg>',
    tablet: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="12" y1="18" x2="12.01" y2="18" stroke-width="2.5" stroke-linecap="round"/></svg>',
    router: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="13" width="20" height="7" rx="2"/><path d="M6 13V7M18 13V7M9 5a4 4 0 0 1 6 0"/></svg>',
    device: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M2 12h20M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/></svg>',
  };

  const ICON_LABELS = {
    ar: { phone: "جوال", laptop: "لابتوب", tv: "تلفاز", iot: "ذكي/مكيف", tablet: "تابلت", router: "راوتر", device: "جهاز" },
    en: { phone: "Phone", laptop: "Laptop", tv: "TV", iot: "Smart/IoT", tablet: "Tablet", router: "Router", device: "Device" }
  };

  const THEMES = [
    { id: "aurora",    ar: "أورورا",     en: "Aurora",    c1: "#38bdf8", c2: "#6366f1", bg: "#070b14" },
    { id: "obsidian",  ar: "أوبسيديان",   en: "Obsidian",  c1: "#0a84ff", c2: "#30d158", bg: "#000000" },
    { id: "telemetry", ar: "رادار تقني", en: "Telemetry", c1: "#10b981", c2: "#f59e0b", bg: "#0a0d0f" },
    { id: "daylight",  ar: "نهاري",      en: "Daylight",  c1: "#2563eb", c2: "#0d9488", bg: "#f4f6fa" },
    { id: "sunset",    ar: "غروب",       en: "Sunset",    c1: "#fb923c", c2: "#f43f5e", bg: "#120d14" },
    { id: "bento",     ar: "بنتو زمردي", en: "Bento",     c1: "#2dd4bf", c2: "#10b981", bg: "#061110" },
  ];

  const REFRESH_OPTIONS = [1, 3, 5, 10, 0];
  const savedRefresh = localStorage.getItem("ng_refresh_sec");
  const defaultLang = (navigator.language || "").toLowerCase().startsWith("ar") ? "ar" : "en";

  const state = {
    lang: localStorage.getItem("ng_lang") || defaultLang,
    theme: localStorage.getItem("ng_theme") || "aurora",
    apiToken: localStorage.getItem("ng_api_token") || "",
    pingTarget: localStorage.getItem("ng_ping_target") || "8.8.8.8",
    wanPings: [],
    lastPingTs: 0,
    refreshSec: savedRefresh !== null ? Number(savedRefresh) : 3,
    hideRouter: localStorage.getItem("ng_hide_router") !== "0",
    tab: "usage",
    period: "day",
    prevPeriod: "day",
    date: "",
    customFrom: "",
    customTo: "",
    today: "",
    net: "all",
    search: "",
    summary: null,
    live: null,
    rulesData: null,
    selectedModalMac: null,
    selectedModalIcon: "device",
    activeCtrlTab: "block",
    autoSwitchedOnce: false,
    liveInFlight: false,
    summaryInFlight: false,
    lastSummaryTs: 0,
    loopTimer: null,
    calYear: 2026,
    calMonth: 11,
    draftFrom: "",
    draftTo: "",
    draftStep: "start",
  };

  const $ = (id) => document.getElementById(id);

  function t(key) {
    return (I18N[state.lang] && I18N[state.lang][key]) || key;
  }

  function applyTheme(themeId) {
    const tObj = THEMES.find((x) => x.id === themeId) || THEMES[0];
    state.theme = tObj.id;
    document.documentElement.setAttribute("data-theme", tObj.id);
    localStorage.setItem("ng_theme", tObj.id);
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute("content", tObj.bg);
    renderThemePicker();
  }

  function renderThemePicker() {
    const el = $("theme-picker");
    if (!el) return;
    el.innerHTML = THEMES.map((th) => {
      const lbl = state.lang === "ar" ? th.ar : th.en;
      const act = state.theme === th.id ? " active" : "";
      return `
        <button type="button" class="theme-pill${act}" data-theme-id="${th.id}">
          <span class="theme-swatches">
            <span class="theme-dot" style="background:${th.bg};"></span>
            <span class="theme-dot" style="background:${th.c1};"></span>
            <span class="theme-dot" style="background:${th.c2};"></span>
          </span>
          <span>${esc(lbl)}</span>
        </button>`;
    }).join("");
    el.querySelectorAll(".theme-pill").forEach((btn) => {
      btn.addEventListener("click", () => applyTheme(btn.dataset.themeId));
    });
  }

  function applyLang() {
    document.documentElement.lang = state.lang;
    document.documentElement.dir = state.lang === "ar" ? "rtl" : "ltr";
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      el.textContent = t(el.dataset.i18n);
    });
    $("search-input").placeholder = t("search_ph");
    $("btn-lang").textContent = state.lang === "ar" ? "English" : "العربية";
    if ($("btn-hide-router")) {
      $("btn-hide-router").textContent = state.hideRouter ? t("on_txt") : t("off_txt");
    }
    renderThemePicker();
    updateRefreshUI();
  }

  function fmtBytes(bytes, split) {
    const b = Math.max(0, Number(bytes) || 0);
    const units = ["B", "KB", "MB", "GB", "TB"];
    let idx = 0;
    let val = b;
    while (val >= 1024 && idx < units.length - 1) {
      val /= 1024;
      idx++;
    }
    const numStr = idx === 0 ? Math.round(val).toString() : val >= 100 ? val.toFixed(1) : val.toFixed(2);
    if (split) return { num: numStr, unit: units[idx] };
    return numStr + " " + units[idx];
  }

  function fmtSpeed(bps) {
    return fmtBytes(bps) + "/s";
  }

  function fmtKbps(kbps) {
    const k = Number(kbps) || 0;
    if (k <= 0) return "∞";
    if (k >= 1024) {
      const m = k / 1024;
      return (Number.isInteger(m) ? m.toString() : m.toFixed(1)) + " Mbps";
    }
    return Math.round(k) + " Kbps";
  }

  function updateAlertsBadge(unread) {
    const badge = $("alerts-badge");
    if (!badge) return;
    const cnt = Number(unread) || 0;
    if (cnt > 0) {
      badge.textContent = cnt > 99 ? "99+" : String(cnt);
      badge.classList.remove("hidden");
    } else {
      badge.classList.add("hidden");
    }
  }

  function esc(str) {
    return String(str || "").replace(/[&<>"']/g, (c) => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[c]));
  }

  function showToast(msg) {
    const el = $("toast");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(el._t);
    el._t = setTimeout(() => el.classList.add("hidden"), 2500);
  }

  function shiftDate(dateStr, deltaDays) {
    const parts = dateStr.split("-").map(Number);
    const dt = new Date(Date.UTC(parts[0], parts[1] - 1, parts[2] + deltaDays));
    return dt.toISOString().slice(0, 10);
  }

  function shiftMonth(dateStr, deltaMonths) {
    const parts = dateStr.split("-").map(Number);
    const dt = new Date(Date.UTC(parts[0], parts[1] - 1 + deltaMonths, 1));
    return dt.toISOString().slice(0, 10);
  }

  function fmtShortDate(dateStr) {
    if (!dateStr) return "—";
    const parts = dateStr.split("-").map(Number);
    const dt = new Date(parts[0], parts[1] - 1, parts[2]);
    const loc = state.lang === "ar" ? "ar-EG" : "en-US";
    return dt.toLocaleDateString(loc, { month: "short", day: "numeric" });
  }

  function formatDateDisplay(period, dateStr) {
    if (period === "hour") return t("last_60m");
    if (period === "nlbw_month") return t("this_month_full");
    if (period === "custom") {
      const f = state.customFrom || dateStr;
      const to = state.customTo || dateStr;
      return f === to ? fmtShortDate(f) : `${fmtShortDate(f)} — ${fmtShortDate(to)}`;
    }
    if (!dateStr) return "—";
    const parts = dateStr.split("-").map(Number);
    const dt = new Date(parts[0], parts[1] - 1, parts[2]);
    const loc = state.lang === "ar" ? "ar-EG" : "en-US";
    if (period === "month") {
      return dt.toLocaleDateString(loc, { year: "numeric", month: "long" });
    }
    if (period === "quarter") {
      return t("last_90d") + dt.toLocaleDateString(loc, { month: "short", day: "numeric" });
    }
    if (period === "week") {
      return t("last_7d") + dt.toLocaleDateString(loc, { month: "short", day: "numeric" });
    }
    return dt.toLocaleDateString(loc, { weekday: "short", day: "numeric", month: "long" });
  }

  // ==================== API CALLS ====================
  async function apiGet(params) {
    const qs = new URLSearchParams(params).toString();
    const headers = {};
    if (state.apiToken) headers["X-NetGlass-Token"] = state.apiToken;
    const res = await fetch(API + "?" + qs, { cache: "no-store", headers });
    if (res.status === 401) {
      showToast(state.lang === "ar" ? "مطلوب رمز الحماية (API Token) في الإعدادات" : "API Token required (set in Settings)");
      throw new Error("HTTP 401");
    }
    if (!res.ok) throw new Error("HTTP " + res.status);
    return res.json();
  }

  async function loadWanPing(force) {
    try {
      const p = { action: "ping", target: state.pingTarget || "8.8.8.8" };
      if (force) p.force = "1";
      const data = await apiGet(p);
      state.wanPings = data.wans || [];
      state.lastPingTs = Date.now();
      renderWanPingWidgets();
      if (state.summary) renderNetworksTab(state.summary);
    } catch (e) {
      console.error("loadWanPing error:", e);
    }
  }

  function pingBadgeMeta(wp) {
    if (!wp) return { cls: "ping-dim", text: "..." };
    if (!wp.up) return { cls: "ping-bad", text: state.lang === "ar" ? "مفصول" : "DOWN" };
    if (wp.status !== "ok") return { cls: "ping-bad", text: state.lang === "ar" ? "لا استجابة" : "Timeout" };
    const ms = Number(wp.avg_ms || 0);
    const cls = ms < 60 ? "ping-good" : (ms < 140 ? "ping-mid" : "ping-bad");
    return { cls, text: `${ms >= 100 ? ms.toFixed(0) : ms.toFixed(1)} ms` };
  }

  function renderWanPingWidgets() {
    const strip = $("live-ping-strip");
    if (!strip) return;
    if (!state.wanPings || state.wanPings.length === 0) {
      strip.innerHTML = "";
      return;
    }
    strip.innerHTML = state.wanPings.map((wp) => {
      const m = pingBadgeMeta(wp);
      return `<div class="live-ping-item ${m.cls}"><span>${esc(wp.name)}</span><strong dir="ltr">${esc(m.text)}</strong></div>`;
    }).join("");
  }

  async function loadSummary() {
    if (state.summaryInFlight) return;
    state.summaryInFlight = true;
    try {
      const params = { action: "summary", period: state.period, net: state.net };
      if (!state.hideRouter) params.show_router = "1";
      if (state.date) params.date = state.date;
      if (state.period === "custom") {
        if (state.customFrom) params.from = state.customFrom;
        if (state.customTo) params.to = state.customTo;
      }
      const data = await apiGet(params);
      state.summary = data;
      state.today = data.today;
      state.lastSummaryTs = Date.now();
      if (!state.date) state.date = data.date;
      if (state.period === "custom") {
        if (!state.customFrom) state.customFrom = data.from || data.today;
        if (!state.customTo) state.customTo = data.to || data.today;
      }

      // Update header live strip
      updateHeaderLive(data.live);
      populateNetworkFilter(data.networks);
      renderUsageTab(data);
      renderNetworksTab(data);
      renderSettingsTab(data);
    } catch (e) {
      console.error("loadSummary error:", e);
    } finally {
      state.summaryInFlight = false;
    }
  }

  async function loadLive() {
    if (state.liveInFlight) return;
    state.liveInFlight = true;
    try {
      const data = await apiGet({ action: "live" });
      state.live = data;
      updateHeaderLive(data);
      patchUsageLiveRates(data.dev_live_rates);
      if (state.tab === "live") {
        renderLiveTab(data);
      }
    } catch (e) {
      console.error("loadLive error:", e);
    } finally {
      state.liveInFlight = false;
    }
  }

  function patchUsageLiveRates(rates) {
    if (!rates) return;
    document.querySelectorAll("[data-live-mac]").forEach((el) => {
      const r = rates[el.dataset.liveMac];
      if (r && ((r.rx_bps || 0) >= 128 || (r.tx_bps || 0) >= 128)) {
        el.textContent = `↓${fmtSpeed(r.rx_bps || 0)}`;
        el.classList.remove("hidden");
      } else {
        el.textContent = "";
        el.classList.add("hidden");
      }
    });
  }

  function updateHeaderLive(live) {
    if (!live) return;
    $("hdr-dl").textContent = "↓ " + fmtSpeed(live.wan_rx_bps || 0);
    $("hdr-ul").textContent = "↑ " + fmtSpeed(live.wan_tx_bps || 0);
  }

  function populateNetworkFilter(networks) {
    if (!networks) return;
    const sel = $("sel-network");
    const current = state.net;
    const opts = [{ val: "all", label: t("all_nets") }];

    (networks.lans || []).forEach((l) => {
      opts.push({ val: "net:" + l.name, label: "🌐 " + l.label });
    });
    (networks.ssids || []).forEach((s) => {
      opts.push({ val: "ssid:" + s.ssid, label: "📶 " + s.ssid + " (" + s.band + ")" });
    });

    sel.innerHTML = opts.map((o) =>
      `<option value="${esc(o.val)}"${o.val === current ? " selected" : ""}>${esc(o.label)}</option>`
    ).join("");
  }

  // ==================== RENDER USAGE TAB ====================
  function renderUsageTab(data) {
    updateAlertsBadge(data.unread_alerts || 0);
    // Date nav state
    $("date-label").textContent = formatDateDisplay(data.period, data.date);
    const navDisabled = (data.period === "hour" || data.period === "nlbw_month");
    const atEnd = data.period === "custom" ? ((state.customTo || data.to) >= data.today) : (data.date >= data.today);
    $("btn-date-prev").disabled = navDisabled;
    $("btn-date-next").disabled = navDisabled || atEnd;
    const dp = $("date-picker");
    if (dp) {
      dp.value = data.date || data.today || "";
      dp.max = data.today || "";
      dp.disabled = navDisabled || data.period === "custom";
      dp.classList.toggle("hidden", data.period === "custom");
    }

    // Hint banner if Day/Hour just started tracking (< 5MB) while nlbwmon already has full month data
    const hint = $("nlbw-hint");
    if ((data.period === "day" || data.period === "hour")
        && data.totals.total < 5 * 1048576
        && data.totals.nlbw_month_total > 10 * 1048576) {
      $("nlbw-hint-text").textContent = t("hint_started").replace("{total}", fmtBytes(data.totals.nlbw_month_total));
      hint.classList.remove("hidden");
    } else {
      hint.classList.add("hidden");
    }

    // Stacked bar chart
    renderStackedBarChart($("usage-chart"), $("chart-peak"), $("chart-tooltip"), data.timeline || [], data.period);

    // Donut & Totals
    const rx = data.totals.rx || 0;
    const tx = data.totals.tx || 0;
    const tot = rx + tx;
    $("sum-rx").textContent = fmtBytes(rx);
    $("sum-tx").textContent = fmtBytes(tx);
    const sp = fmtBytes(tot, true);
    $("sum-total-num").textContent = sp.num;
    $("sum-total-unit").textContent = sp.unit;

    const circ = 2 * Math.PI * 50; // 314.16
    const dlLen = tot > 0 ? (rx / tot) * circ : 0;
    const ulLen = tot > 0 ? (tx / tot) * circ : 0;
    const dlEl = $("donut-dl");
    const ulEl = $("donut-ul");
    dlEl.setAttribute("stroke-dasharray", `${dlLen.toFixed(1)} ${circ.toFixed(1)}`);
    dlEl.setAttribute("stroke-dashoffset", "0");
    ulEl.setAttribute("stroke-dasharray", `${ulLen.toFixed(1)} ${circ.toFixed(1)}`);
    ulEl.setAttribute("stroke-dashoffset", (-dlLen).toFixed(1));

    // Quick Network Split buttons (replacing Mobile / Wi-Fi in GlassWire)
    const splitWrap = $("net-split-cols");
    const lans = (data.networks && data.networks.lans) || [];
    splitWrap.innerHTML = lans.map((l) => {
      const fval = "net:" + l.name;
      const isAct = state.net === fval;
      return `
        <button class="net-mini-btn${isAct ? " active" : ""}" data-net="${esc(fval)}">
          <span class="net-mini-name">${esc(l.short_label || l.name)} (${esc(l.name)})</span>
          <span class="net-mini-val">${esc(fmtBytes(l.total))}</span>
        </button>`;
    }).join("");

    splitWrap.querySelectorAll(".net-mini-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.net = state.net === btn.dataset.net ? "all" : btn.dataset.net;
        loadSummary();
      });
    });

    // Filtered devices list
    const q = state.search.trim().toLowerCase();
    const devs = (data.devices || []).filter((d) => {
      if (!q) return true;
      const hay = [
        d.name, d.hostname, d.mac, d.current_ssid, d.current_net,
        (d.ips || []).join(" "),
        (d.ssid_list || []).map((s) => s.ssid + " " + s.net).join(" ")
      ].join(" ").toLowerCase();
      return hay.includes(q);
    });

    $("devices-count").textContent = devs.length;
    const listEl = $("device-list");
    if (devs.length === 0) {
      listEl.innerHTML = `<div class="empty-state">${esc(t("no_devices"))}</div>`;
      return;
    }

    const maxTot = Math.max(1, devs[0].total || 1);
    listEl.innerHTML = devs.map((d) => renderDeviceRow(d, maxTot)).join("");

    listEl.querySelectorAll(".dev-row").forEach((row) => {
      row.addEventListener("click", () => openDeviceModal(row.dataset.mac));
    });
  }

  function renderDeviceRow(d, maxTot) {
    const pctDl = Math.min(100, (d.rx / maxTot) * 100);
    const pctUl = Math.min(100 - pctDl, (d.tx / maxTot) * 100);
    const iconSvg = ICONS[d.icon] || ICONS.device;

    // Network / SSID chips
    const chips = [];
    if (d.online && d.current_ssid) {
      const isNet2 = d.current_net && d.current_net.toLowerCase() !== "lan";
      chips.push(`<span class="net-chip${isNet2 ? " net2" : ""}">📶 ${esc(d.current_ssid)}</span>`);
      if (d.current_band) {
        chips.push(`<span class="net-chip${d.current_band === "5GHz" ? " band5" : ""}">${esc(d.current_band)}</span>`);
      }
      if (d.signal) {
        chips.push(`<span class="net-chip sig">${d.signal} dBm</span>`);
      }
    } else if (d.ssid_list && d.ssid_list.length > 0) {
      d.ssid_list.slice(0, 2).forEach((s) => {
        const isNet2 = s.net && s.net.toLowerCase() !== "lan";
        chips.push(`<span class="net-chip${isNet2 ? " net2" : ""}">${esc(s.ssid)}</span>`);
      });
    }
    if (d.ips && d.ips.length > 0) {
      chips.push(`<span class="net-chip ip-chip">${esc(d.ips[0])}</span>`);
    }
    if (d.merged_count && d.merged_count > 1) {
      chips.push(`<span class="net-chip merged-chip">🔗 ${d.merged_count} MAC</span>`);
    }
    if (d.is_random_mac) {
      chips.push(`<span class="net-chip rand-chip">🎲 ${esc(t("rand_mac"))}</span>`);
    }
    if (d.blocks && d.blocks.length > 0) {
      const hasNetBlock = d.blocks.some((b) => b.type === "internet");
      const hasAppBlock = d.blocks.some((b) => b.type === "apps");
      if (hasNetBlock) chips.push(`<span class="net-chip block-chip">${esc(t("blocked_badge"))}</span>`);
      if (hasAppBlock) chips.push(`<span class="net-chip appblock-chip">${esc(t("apps_blocked_badge"))}</span>`);
      d.blocks.forEach((b) => {
        if (b.type === "speed") {
          const parts = [];
          if (b.dl_kbps > 0) parts.push("↓" + fmtKbps(b.dl_kbps));
          if (b.ul_kbps > 0) parts.push("↑" + fmtKbps(b.ul_kbps));
          if (parts.length > 0) {
            chips.push(`<span class="net-chip speed-chip">⚡ ${esc(parts.join(" "))}</span>`);
          }
        } else if (b.type === "quota") {
          const pct = Math.min(999, Math.round(b.pct || 0));
          const cls = b.enforced ? " exceeded" : (pct >= 80 ? " warn" : "");
          const limTxt = fmtBytes(b.limit_bytes || (b.limit_mb || 0) * 1048576);
          chips.push(`<span class="net-chip quota-chip${cls}">📊 ${esc(fmtBytes(b.used_bytes || 0))}/${esc(limTxt)} (${pct}%)</span>`);
        } else if (b.type === "schedule") {
          const cls = b.enforced ? " enforced" : "";
          chips.push(`<span class="net-chip sched-chip${cls}">⏰ ${esc(b.start_time || "")}-${esc(b.end_time || "")}</span>`);
        }
      });
    }
    const lr = (state.live && state.live.dev_live_rates && state.live.dev_live_rates[d.mac])
      || { rx_bps: d.live_rx_bps || 0, tx_bps: d.live_tx_bps || 0 };
    const hasLive = (lr.rx_bps || 0) >= 128 || (lr.tx_bps || 0) >= 128;
    chips.push(`<span class="net-chip live-rate${hasLive ? "" : " hidden"}" data-live-mac="${esc(d.mac)}">${hasLive ? "↓" + esc(fmtSpeed(lr.rx_bps || 0)) : ""}</span>`);

    return `
      <div class="dev-row" data-mac="${esc(d.mac)}">
        <div class="dev-avatar">
          ${iconSvg}
          ${d.online ? '<span class="online-dot"></span>' : ""}
        </div>
        <div class="dev-main">
          <div class="dev-top">
            <span class="dev-name">${esc(d.name)}</span>
            <span class="dev-total">${esc(fmtBytes(d.total))}</span>
          </div>
          <div class="dev-badges">${chips.join("")}</div>
          <div class="usage-bar-track">
            <div class="usage-bar-dl" style="width:${pctDl.toFixed(1)}%"></div>
            <div class="usage-bar-ul" style="width:${pctUl.toFixed(1)}%"></div>
          </div>
        </div>
      </div>`;
  }

  // ==================== SVG STACKED BAR CHART ====================
  function renderStackedBarChart(container, peakEl, tooltipEl, buckets, period) {
    const W = 560, H = 148, padL = 6, padR = 6, padT = 8, padB = 22;
    const plotW = W - padL - padR;
    const plotH = H - padT - padB;

    let maxVal = 0;
    buckets.forEach((b) => {
      const tot = (b.rx || 0) + (b.tx || 0);
      if (tot > maxVal) maxVal = tot;
    });
    if (peakEl) peakEl.textContent = maxVal > 0 ? fmtBytes(maxVal) : "0 B";
    if (tooltipEl) tooltipEl.textContent = "";

    const n = Math.max(1, buckets.length);
    const slotW = plotW / n;
    const barW = Math.max(3, Math.min(26, slotW * 0.62));
    const scaleMax = maxVal > 0 ? maxVal : 1;

    // Grid lines
    let svg = `<svg viewBox="0 0 ${W} ${H}" preserveAspectRatio="none">`;
    [0.25, 0.5, 0.75, 1].forEach((f) => {
      const y = padT + plotH * (1 - f);
      svg += `<line x1="${padL}" y1="${y.toFixed(1)}" x2="${W - padR}" y2="${y.toFixed(1)}" stroke="rgba(255,255,255,0.05)" stroke-dasharray="3 4"/>`;
    });
    svg += `<line x1="${padL}" y1="${padT + plotH}" x2="${W - padR}" y2="${padT + plotH}" stroke="rgba(255,255,255,0.12)"/>`;

    // Label step
    const labelStep = n > 60 ? 15 : n > 30 ? 10 : n > 16 ? 6 : n > 8 ? 2 : 1;

    buckets.forEach((b, i) => {
      const rx = b.rx || 0;
      const tx = b.tx || 0;
      const tot = rx + tx;
      const cx = padL + i * slotW + slotW / 2;
      const x = cx - barW / 2;

      const totH = tot > 0 ? Math.max(3, (tot / scaleMax) * plotH) : 0;
      const ulH = tot > 0 ? (tx / tot) * totH : 0;
      const dlH = totH - ulH;
      const baseY = padT + plotH;

      // Subtle background bar track for active feeling
      svg += `<rect x="${x.toFixed(1)}" y="${padT}" width="${barW.toFixed(1)}" height="${plotH}" rx="${Math.min(4, barW / 2).toFixed(1)}" fill="rgba(255,255,255,0.02)"/>`;

      if (totH > 0) {
        if (dlH > 0) {
          svg += `<rect x="${x.toFixed(1)}" y="${(baseY - totH).toFixed(1)}" width="${barW.toFixed(1)}" height="${dlH.toFixed(1)}" rx="2" fill="#6366f1"/>`;
        }
        if (ulH > 0) {
          svg += `<rect x="${x.toFixed(1)}" y="${(baseY - ulH).toFixed(1)}" width="${barW.toFixed(1)}" height="${ulH.toFixed(1)}" rx="2" fill="#00e5ff"/>`;
        }
      }

      // Interactive hit zone
      svg += `<rect class="bar-hit" data-idx="${i}" x="${(padL + i * slotW).toFixed(1)}" y="${padT}" width="${slotW.toFixed(1)}" height="${plotH}" fill="transparent" style="cursor:pointer"/>`;

      if (i % labelStep === 0 || i === n - 1) {
        const lbl = (b.label || "").slice(0, 10);
        svg += `<text x="${cx.toFixed(1)}" y="${H - 5}" text-anchor="middle" fill="#64748b" font-size="10">${esc(lbl)}</text>`;
      }
    });

    svg += `</svg>`;
    container.innerHTML = svg;

    if (tooltipEl) {
      container.querySelectorAll(".bar-hit").forEach((rect) => {
        const show = () => {
          const b = buckets[Number(rect.dataset.idx)];
          if (!b) return;
          tooltipEl.textContent = `${b.label}  ↓${fmtBytes(b.rx)}  ↑${fmtBytes(b.tx)}`;
        };
        rect.addEventListener("mouseenter", show);
        rect.addEventListener("click", show);
      });
    }
  }

  // ==================== NETWORKS TAB ====================
  function renderNetworksTab(data) {
    const nets = data.networks || {};

    // Wi-Fi SSID cards
    $("ssid-cards").innerHTML = (nets.ssids || []).map((s) => {
      const isNet2 = s.network && s.network.toLowerCase() !== "lan";
      return `
        <div class="net-card" data-jump-net="ssid:${esc(s.ssid)}">
          <div class="net-card-head">
            <span class="net-card-title">📶 ${esc(s.ssid)}</span>
            <span class="net-chip${s.band === "5GHz" ? " band5" : ""}">${esc(s.band)}</span>
          </div>
          <div class="net-card-total">${esc(fmtBytes(s.total))}</div>
          <div class="net-card-sub">
            <span class="net-chip${isNet2 ? " net2" : ""}">${esc(s.network)}</span>
            <span>${s.online_count} ${esc(t("connected_cnt"))}</span>
          </div>
          <div class="net-card-sub" style="margin-top:6px;direction:ltr;">
            <span class="speed-dl">↓ ${esc(fmtSpeed(s.live_dl_bps))}</span>
            <span class="speed-ul">↑ ${esc(fmtSpeed(s.live_ul_bps))}</span>
          </div>
        </div>`;
    }).join("");

    // Logical LAN cards
    $("lan-cards").innerHTML = (nets.lans || []).map((l) => {
      return `
        <div class="net-card" data-jump-net="net:${esc(l.name)}">
          <div class="net-card-head">
            <span class="net-card-title">🌐 ${esc(l.name)}</span>
            <span class="net-chip ip-chip">${esc(l.cidr)}</span>
          </div>
          <div class="net-card-total">${esc(fmtBytes(l.total))}</div>
          <div class="net-card-sub">
            <span>${esc(l.short_label || l.label)}</span>
            <span>${l.online_count} ${esc(t("connected_cnt"))}</span>
          </div>
          <div class="net-card-sub" style="margin-top:6px;direction:ltr;">
            <span class="speed-dl">↓ ${esc(fmtBytes(l.rx))}</span>
            <span class="speed-ul">↑ ${esc(fmtBytes(l.tx))}</span>
          </div>
        </div>`;
    }).join("");

    // WAN uplinks + real-time WAN Ping
    const pingByWan = {};
    (state.wanPings || []).forEach((p) => { pingByWan[p.name] = p; });
    const wans = (state.wanPings && state.wanPings.length > 0)
      ? state.wanPings
      : (nets.wans ? Object.values(nets.wans) : []);
    $("wan-cards").innerHTML = wans.map((w) => {
      const wp = pingByWan[w.name] || (w.avg_ms !== undefined ? w : null);
      const pm = pingBadgeMeta(wp);
      const rangeTxt = (wp && wp.status === "ok")
        ? `min ${Number(wp.min_ms || 0).toFixed(1)} / max ${Number(wp.max_ms || 0).toFixed(1)} ms`
        : "";
      return `
      <div class="net-card" style="cursor:default">
        <div class="net-card-head">
          <span class="net-card-title">⚡ ${esc(w.name)}</span>
          <span class="ping-pill ${pm.cls}" dir="ltr">${esc(pm.text)}</span>
        </div>
        <div class="net-card-sub" style="margin-bottom:4px;">
          <span class="net-chip ${w.up ? "sig" : ""}">${w.up ? "UP" : "DOWN"}</span>
          <span class="net-chip ip-chip">${esc(w.ip || w.device || "")}</span>
        </div>
        ${rangeTxt ? `<div class="net-card-sub" style="direction:ltr;font-size:11px;opacity:.8;">${esc(rangeTxt)}</div>` : ""}
      </div>`;
    }).join("");

    document.querySelectorAll("[data-jump-net]").forEach((card) => {
      card.addEventListener("click", () => {
        state.net = card.dataset.jumpNet;
        switchTab("usage");
        loadSummary();
      });
    });
  }

  // ==================== LIVE TAB ====================
  function renderLiveTab(data) {
    $("live-big-dl").textContent = fmtSpeed(data.wan_rx_bps || 0);
    $("live-big-ul").textContent = fmtSpeed(data.wan_tx_bps || 0);

    const hist = data.speed_history || [];
    renderWaveChart($("live-wave-chart"), $("live-peak"), hist);

    const clients = data.online_clients || [];
    $("live-online-count").textContent = clients.length;
    const listEl = $("live-client-list");
    if (clients.length === 0) {
      listEl.innerHTML = `<div class="empty-state">${esc(t("no_devices"))}</div>`;
      return;
    }

    listEl.innerHTML = clients.map((c) => {
      const isNet2 = c.current_net && c.current_net.toLowerCase() !== "lan";
      return `
        <div class="dev-row" data-mac="${esc(c.mac)}">
          <div class="dev-avatar">
            ${ICONS[c.icon] || ICONS.device}
            <span class="online-dot"></span>
          </div>
          <div class="dev-main">
            <div class="dev-top">
              <span class="dev-name">${esc(c.name)}</span>
              <span class="dev-total" style="font-size:12px;">
                <span class="speed-dl">↓${esc(fmtSpeed(c.live_rx_bps))}</span>
                <span class="speed-ul"> ↑${esc(fmtSpeed(c.live_tx_bps))}</span>
              </span>
            </div>
            <div class="dev-badges">
              <span class="net-chip${isNet2 ? " net2" : ""}">📶 ${esc(c.current_ssid)}</span>
              <span class="net-chip${c.current_band === "5GHz" ? " band5" : ""}">${esc(c.current_band)}</span>
              <span class="net-chip sig">${c.signal} dBm</span>
              ${c.tx_mbps ? `<span class="net-chip ip-chip">${c.tx_mbps} Mbps</span>` : ""}
              ${c.ip ? `<span class="net-chip ip-chip">${esc(c.ip)}</span>` : ""}
            </div>
          </div>
        </div>`;
    }).join("");

    listEl.querySelectorAll(".dev-row").forEach((row) => {
      row.addEventListener("click", () => openDeviceModal(row.dataset.mac));
    });
  }

  function renderWaveChart(container, peakEl, samples) {
    const W = 560, H = 145, padT = 10, padB = 14;
    const plotH = H - padT - padB;
    let maxBps = 1024;
    samples.forEach((s) => {
      if ((s.rx_bps || 0) > maxBps) maxBps = s.rx_bps;
      if ((s.tx_bps || 0) > maxBps) maxBps = s.tx_bps;
    });
    if (peakEl) peakEl.textContent = fmtSpeed(maxBps);

    const pts = samples.length >= 2 ? samples : [{ rx_bps: 0, tx_bps: 0 }, { rx_bps: 0, tx_bps: 0 }];
    const stepX = W / (pts.length - 1);

    const buildPath = (key) => {
      const coords = pts.map((p, i) => {
        const x = (i * stepX).toFixed(1);
        const y = (padT + plotH - ((p[key] || 0) / maxBps) * plotH).toFixed(1);
        return `${x},${y}`;
      });
      const line = "M " + coords.join(" L ");
      const area = line + ` L ${W},${padT + plotH} L 0,${padT + plotH} Z`;
      return { line, area };
    };

    const dl = buildPath("rx_bps");
    const ul = buildPath("tx_bps");

    container.innerHTML = `
      <svg viewBox="0 0 ${W} ${H}" preserveAspectRatio="none">
        <defs>
          <linearGradient id="gDl" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#6366f1" stop-opacity="0.45"/>
            <stop offset="100%" stop-color="#6366f1" stop-opacity="0.02"/>
          </linearGradient>
          <linearGradient id="gUl" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#00e5ff" stop-opacity="0.38"/>
            <stop offset="100%" stop-color="#00e5ff" stop-opacity="0.02"/>
          </linearGradient>
        </defs>
        <path d="${dl.area}" fill="url(#gDl)"/>
        <path d="${dl.line}" fill="none" stroke="#6366f1" stroke-width="2.5"/>
        <path d="${ul.area}" fill="url(#gUl)"/>
        <path d="${ul.line}" fill="none" stroke="#00e5ff" stroke-width="2.2"/>
      </svg>`;
  }

  // ==================== SETTINGS TAB ====================
  function renderSettingsTab(data) {
    const st = data.storage;
    if (!st) return;
    const modeLabel = st.type === "usb" ? t("storage_usb") : t("storage_flash");
    const fs = st.fs;
    let info = `${modeLabel} (${st.data_dir})`;
    if (fs) {
      info += ` — ${fmtBytes(fs.avail_kb * 1024)} ${t("free_space")} / ${fmtBytes(fs.total_kb * 1024)}`;
      $("storage-bar").style.width = `${fs.use_pct || 0}%`;
    }
    $("storage-info").textContent = info;
  }

  // ==================== DEVICE DETAIL MODAL ====================
  async function openDeviceModal(mac) {
    state.selectedModalMac = mac;
    const modal = $("device-modal");
    modal.classList.remove("hidden");
    $("modal-name").textContent = "...";
    $("modal-sub").textContent = mac.toUpperCase();
    $("modal-body").innerHTML = `<div class="empty-state">...</div>`;

    try {
      const devParams = {
        action: "device",
        mac: mac,
        period: state.period,
        date: state.date || state.today
      };
      if (state.period === "custom") {
        devParams.from = state.customFrom || state.today;
        devParams.to = state.customTo || state.today;
      }
      const data = await apiGet(devParams);
      const d = data.device;
      state.selectedModalIcon = d.icon || "device";
      $("modal-icon").innerHTML = (ICONS[d.icon] || ICONS.device) + (d.online ? '<span class="online-dot"></span>' : "");
      $("modal-name").textContent = d.name;
      $("modal-sub").textContent = [d.mac.toUpperCase(), (d.ips || []).join(", ")].filter(Boolean).join(" • ");

      const statusChip = d.online
        ? `<span class="net-chip sig">● ${esc(t("online"))}: ${esc(d.current_ssid)} (${esc(d.current_band)}) ${d.signal} dBm</span>`
        : `<span class="net-chip ip-chip">○ ${esc(t("offline"))}</span>`;

      const ssidMax = Math.max(1, ...(data.by_ssid || []).map((s) => s.total));
      const ssidHtml = (data.by_ssid || []).length > 0
        ? (data.by_ssid || []).map((s) => {
            const pDl = (s.rx / ssidMax) * 100;
            const pUl = (s.tx / ssidMax) * 100;
            const isNet2 = s.net && s.net.toLowerCase() !== "lan";
            return `
              <div class="breakdown-item">
                <div class="breakdown-top">
                  <span><span class="net-chip${isNet2 ? " net2" : ""}">📶 ${esc(s.ssid)}</span> ${s.band ? `<span class="net-chip">${esc(s.band)}</span>` : ""}</span>
                  <span style="direction:ltr">${esc(fmtBytes(s.total))}</span>
                </div>
                <div class="net-card-sub" style="margin-bottom:5px;direction:ltr;">
                  <span class="speed-dl">↓ ${esc(fmtBytes(s.rx))}</span>
                  <span class="speed-ul">↑ ${esc(fmtBytes(s.tx))}</span>
                </div>
                <div class="usage-bar-track">
                  <div class="usage-bar-dl" style="width:${pDl.toFixed(1)}%"></div>
                  <div class="usage-bar-ul" style="width:${pUl.toFixed(1)}%"></div>
                </div>
              </div>`;
          }).join("")
        : `<div class="empty-state">${esc(t("no_devices"))}</div>`;

      const protoMax = Math.max(1, ...(data.protocols || []).map((p) => p.total));
      const protoHtml = (data.protocols || []).map((p) => {
        const pDl = (p.rx / protoMax) * 100;
        const pUl = (p.tx / protoMax) * 100;
        return `
          <div class="breakdown-item">
            <div class="breakdown-top">
              <span>${esc(p.name)}</span>
              <span style="direction:ltr">${esc(fmtBytes(p.total))}</span>
            </div>
            <div class="usage-bar-track">
              <div class="usage-bar-dl" style="width:${pDl.toFixed(1)}%"></div>
              <div class="usage-bar-ul" style="width:${pUl.toFixed(1)}%"></div>
            </div>
          </div>`;
      }).join("");

      const iconOpts = Object.keys(ICONS).map((k) => {
        const lbl = (ICON_LABELS[state.lang] && ICON_LABELS[state.lang][k]) || k;
        return `<button type="button" class="icon-opt${k === state.selectedModalIcon ? " active" : ""}" data-icon="${k}">${esc(lbl)}</button>`;
      }).join("");

      // Available networks for blocking
      const netOpts = [`<option value="all">${esc(t("all_nets"))}</option>`]
        .concat((data.avail_nets || []).map((n) => `<option value="${esc(n.name)}">${esc(n.label || n.name)}</option>`))
        .join("");

      // Pre-fill existing app rule if any
      const existingAppRule = (data.rules || []).find((r) => r.type === "apps");
      const selectedApps = new Set(existingAppRule ? (existingAppRule.apps || []) : []);
      const existingDomains = existingAppRule ? (existingAppRule.domains || []).join(", ") : "";

      const appChipsHtml = (data.app_catalog || []).map((a) => {
        const lbl = state.lang === "ar" ? a.ar : a.en;
        return `<button type="button" class="app-chip${selectedApps.has(a.id) ? " selected" : ""}" data-app-id="${esc(a.id)}">${esc(lbl)}</button>`;
      }).join("");

      const existingSpeedRule = (data.rules || []).find((r) => r.type === "speed");
      const existingQuotaRule = (data.rules || []).find((r) => r.type === "quota");
      const existingSchedRule = (data.rules || []).find((r) => r.type === "schedule");
      const dynState = data.dynamic_state || {};

      // Pre-fill speed inputs nicely in Mbps or Kbps
      const splitSpeed = (kbps) => {
        const k = Number(kbps) || 0;
        if (k <= 0) return { val: "", unit: "mbps" };
        if (k >= 1024 && k % 256 === 0) return { val: String(k / 1024), unit: "mbps" };
        return { val: String(k), unit: "kbps" };
      };
      const initDl = splitSpeed(existingSpeedRule && existingSpeedRule.dl_kbps);
      const initUl = splitSpeed(existingSpeedRule && existingSpeedRule.ul_kbps);

      // Pre-fill quota inputs nicely in GB or MB
      let initQVal = "2", initQUnit = "gb";
      if (existingQuotaRule && existingQuotaRule.limit_mb) {
        const lm = Number(existingQuotaRule.limit_mb);
        if (lm >= 1024 && lm % 256 === 0) { initQVal = String(lm / 1024); initQUnit = "gb"; }
        else { initQVal = String(lm); initQUnit = "mb"; }
      }
      const initQPeriod = (existingQuotaRule && existingQuotaRule.quota_period) || "day";
      const initQExceed = (existingQuotaRule && existingQuotaRule.on_exceed) || "block";
      const initQThrottle = String((existingQuotaRule && existingQuotaRule.throttle_kbps) || 512);

      // Pre-fill schedule inputs
      const initSchStart = (existingSchedRule && existingSchedRule.start_time) || "23:00";
      const initSchEnd = (existingSchedRule && existingSchedRule.end_time) || "06:00";

      // Active rules on this device
      const devRulesHtml = (data.rules || []).map((r) => renderRuleMiniRow(r, data.app_catalog || [], data.avail_nets || [], dynState)).join("");

      // MACs list & merge target options
      const macsDetail = data.macs_detail || [{ mac: d.mac, random: d.is_random_mac, online: d.online, ssid: d.current_ssid }];
      const macsHtml = macsDetail.map((m) => `
        <div class="mac-pill-row">
          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
            <span class="mac-mono">${esc(m.mac.toUpperCase())}</span>
            ${m.random ? `<span class="net-chip rand-chip">🎲 ${esc(t("rand_mac"))}</span>` : ""}
            ${m.online && m.ssid ? `<span class="net-chip sig">${esc(m.ssid)}</span>` : ""}
          </div>
          ${macsDetail.length > 1 ? `<button type="button" class="mini-btn del btn-unmerge-mac" data-unmerge="${esc(m.mac)}">${esc(t("unmerge_btn"))}</button>` : ""}
        </div>`).join("");

      const groupMacSet = new Set(d.macs || [d.mac]);
      const otherDevs = ((state.summary && state.summary.devices) || []).filter((od) => !groupMacSet.has(od.mac));
      const mergeOpts = [`<option value="">${esc(t("merge_select_ph"))}</option>`]
        .concat(otherDevs.map((od) => `<option value="${esc(od.mac)}">${esc(od.name)} (${esc(od.mac.toUpperCase())})</option>`))
        .join("");

      const ct = state.activeCtrlTab || "block";

      $("modal-body").innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
            ${statusChip}
            ${d.online ? `<button type="button" id="btn-kick-dev" class="btn-kick">${esc(t("kick_btn"))}</button>` : ""}
          </div>
          <span style="font-weight:800;font-size:15px;direction:ltr;">
            ↓ ${esc(fmtBytes(data.totals.rx))} &nbsp; ↑ ${esc(fmtBytes(data.totals.tx))}
          </span>
        </div>

        <div class="chart-card" style="margin-bottom:0;">
          <div class="chart-meta">
            <span id="modal-peak" class="chart-peak"></span>
            <span id="modal-tip" class="chart-tooltip"></span>
          </div>
          <div id="modal-chart" class="usage-chart" style="height:120px;"></div>
        </div>

        <!-- Unified 4-Tab Device Control Card -->
        <div class="ctrl-card">
          <div class="modal-section-title" style="margin-bottom:0;color:#c7d2fe;">${esc(t("ctrl_title"))}</div>
          <div class="fw-row">
            <label for="fw-net-sel" style="font-size:12px;color:var(--text-dim);">${esc(t("ctrl_net_label"))}</label>
            <select id="fw-net-sel" class="glass-select" style="flex:1;padding:7px 12px;font-size:12.5px;">${netOpts}</select>
          </div>

          <div class="ctrl-tabs" id="ctrl-tabs">
            <button type="button" class="ctrl-tab${ct === "block" ? " active" : ""}" data-ctrl-tab="block">${esc(t("tab_block"))}</button>
            <button type="button" class="ctrl-tab${ct === "speed" ? " active" : ""}" data-ctrl-tab="speed">${esc(t("tab_speed"))}</button>
            <button type="button" class="ctrl-tab${ct === "quota" ? " active" : ""}" data-ctrl-tab="quota">${esc(t("tab_quota"))}</button>
            <button type="button" class="ctrl-tab${ct === "schedule" ? " active" : ""}" data-ctrl-tab="schedule">${esc(t("tab_schedule"))}</button>
          </div>

          <!-- Pane 1: Block Internet & Apps -->
          <div class="ctrl-pane${ct === "block" ? " active" : ""}" id="pane-block">
            <button type="button" id="btn-fw-block-net" class="btn-danger">${esc(t("block_net_btn"))}</button>
            <div style="border-top:1px solid var(--border);padding-top:10px;display:flex;flex-direction:column;gap:8px;">
              <div style="font-size:12px;color:var(--text-dim);font-weight:600;">${esc(t("apps_block_title"))}</div>
              <div class="app-chips-grid" id="fw-app-chips">${appChipsHtml}</div>
              <input type="text" id="fw-custom-domains" class="rename-input" value="${esc(existingDomains)}" placeholder="${esc(t("custom_dom_ph"))}" style="direction:ltr;font-size:13px;">
              <button type="button" id="btn-fw-block-apps" class="btn-primary">${esc(t("apply_apps_btn"))}</button>
            </div>
          </div>

          <!-- Pane 2: Speed Limit -->
          <div class="ctrl-pane${ct === "speed" ? " active" : ""}" id="pane-speed">
            <div class="ctrl-grid-2">
              <div class="ctrl-field">
                <label for="spd-dl-val">↓ ${esc(t("dl_limit"))}</label>
                <div class="ctrl-input-group">
                  <input type="number" id="spd-dl-val" min="0" step="0.5" placeholder="0" value="${esc(initDl.val)}">
                  <select id="spd-dl-unit">
                    <option value="mbps"${initDl.unit === "mbps" ? " selected" : ""}>Mbps</option>
                    <option value="kbps"${initDl.unit === "kbps" ? " selected" : ""}>Kbps</option>
                  </select>
                </div>
              </div>
              <div class="ctrl-field">
                <label for="spd-ul-val">↑ ${esc(t("ul_limit"))}</label>
                <div class="ctrl-input-group">
                  <input type="number" id="spd-ul-val" min="0" step="0.5" placeholder="0" value="${esc(initUl.val)}">
                  <select id="spd-ul-unit">
                    <option value="mbps"${initUl.unit === "mbps" ? " selected" : ""}>Mbps</option>
                    <option value="kbps"${initUl.unit === "kbps" ? " selected" : ""}>Kbps</option>
                  </select>
                </div>
              </div>
            </div>
            <div style="font-size:11.5px;color:var(--text-dim);">${esc(t("speed_presets"))}</div>
            <div class="preset-row" id="speed-presets">
              <button type="button" class="preset-btn" data-dl="512" data-ul="512">512K / 512K</button>
              <button type="button" class="preset-btn" data-dl="1024" data-ul="512">1M / 512K</button>
              <button type="button" class="preset-btn" data-dl="2048" data-ul="1024">2M / 1M</button>
              <button type="button" class="preset-btn" data-dl="5120" data-ul="2048">5M / 2M</button>
              <button type="button" class="preset-btn" data-dl="10240" data-ul="5120">10M / 5M</button>
            </div>
            <div style="font-size:11px;color:var(--text-muted);">${esc(t("speed_hint"))}</div>
            <button type="button" id="btn-ctrl-speed" class="btn-primary">${esc(t("apply_speed_btn"))}</button>
          </div>

          <!-- Pane 3: Data Usage Quota -->
          <div class="ctrl-pane${ct === "quota" ? " active" : ""}" id="pane-quota">
            <div class="ctrl-grid-2">
              <div class="ctrl-field">
                <label for="qta-period">${esc(t("quota_period"))}</label>
                <select id="qta-period" class="glass-select" style="padding:8px 10px;font-size:12.5px;">
                  <option value="day"${initQPeriod === "day" ? " selected" : ""}>${esc(t("q_day"))}</option>
                  <option value="week"${initQPeriod === "week" ? " selected" : ""}>${esc(t("q_week"))}</option>
                  <option value="month"${initQPeriod === "month" ? " selected" : ""}>${esc(t("q_month"))}</option>
                </select>
              </div>
              <div class="ctrl-field">
                <label for="qta-val">${esc(t("quota_limit"))}</label>
                <div class="ctrl-input-group">
                  <input type="number" id="qta-val" min="1" step="0.5" value="${esc(initQVal)}">
                  <select id="qta-unit">
                    <option value="gb"${initQUnit === "gb" ? " selected" : ""}>GB</option>
                    <option value="mb"${initQUnit === "mb" ? " selected" : ""}>MB</option>
                  </select>
                </div>
              </div>
            </div>
            <div class="ctrl-grid-2">
              <div class="ctrl-field">
                <label for="qta-exceed">${esc(t("on_exceed"))}</label>
                <select id="qta-exceed" class="glass-select" style="padding:8px 10px;font-size:12.5px;">
                  <option value="block"${initQExceed === "block" ? " selected" : ""}>${esc(t("exceed_block"))}</option>
                  <option value="throttle"${initQExceed === "throttle" ? " selected" : ""}>${esc(t("exceed_throttle"))}</option>
                </select>
              </div>
              <div class="ctrl-field${initQExceed === "throttle" ? "" : " hidden"}" id="qta-throttle-wrap">
                <label for="qta-throttle-kbps">${esc(t("throttle_speed"))}</label>
                <select id="qta-throttle-kbps" class="glass-select" style="padding:8px 10px;font-size:12.5px;direction:ltr;">
                  <option value="256"${initQThrottle === "256" ? " selected" : ""}>256 Kbps</option>
                  <option value="512"${initQThrottle === "512" ? " selected" : ""}>512 Kbps</option>
                  <option value="1024"${initQThrottle === "1024" ? " selected" : ""}>1 Mbps</option>
                  <option value="2048"${initQThrottle === "2048" ? " selected" : ""}>2 Mbps</option>
                </select>
              </div>
            </div>
            <button type="button" id="btn-ctrl-quota" class="btn-primary">${esc(t("apply_quota_btn"))}</button>
          </div>

          <!-- Pane 4: Time Schedule / Bedtime Mode -->
          <div class="ctrl-pane${ct === "schedule" ? " active" : ""}" id="pane-schedule">
            <div class="ctrl-grid-2">
              <div class="ctrl-field">
                <label for="sch-start">${esc(t("sched_start"))}</label>
                <input type="time" id="sch-start" class="time-input" value="${esc(initSchStart)}">
              </div>
              <div class="ctrl-field">
                <label for="sch-end">${esc(t("sched_end"))}</label>
                <input type="time" id="sch-end" class="time-input" value="${esc(initSchEnd)}">
              </div>
            </div>
            <div style="font-size:11.5px;color:var(--text-muted);">${esc(t("sched_hint"))}</div>
            <button type="button" id="btn-ctrl-sched" class="btn-primary">${esc(t("apply_sched_btn"))}</button>
          </div>

          ${devRulesHtml ? `<div class="breakdown-list" id="dev-active-rules">${devRulesHtml}</div>` : ""}
        </div>

        <div>
          <div class="modal-section-title">${esc(t("by_ssid"))}</div>
          <div class="breakdown-list">${ssidHtml}</div>
        </div>

        ${protoHtml ? `
        <div>
          <div class="modal-section-title">${esc(t("by_proto"))}</div>
          <div class="breakdown-list">${protoHtml}</div>
        </div>` : ""}

        <!-- MACs & Device Merging Card -->
        <div class="merge-card">
          <div class="modal-section-title" style="margin-bottom:0;color:#c4b5fd;">${esc(t("merge_title"))}</div>
          <div class="breakdown-list">${macsHtml}</div>
          ${otherDevs.length > 0 ? `
          <div class="rename-row">
            <select id="sel-merge-target" class="glass-select" style="flex:1;padding:8px 12px;font-size:12.5px;">${mergeOpts}</select>
            <button type="button" id="btn-merge-apply" class="btn-primary">${esc(t("merge_btn"))}</button>
          </div>` : ""}
        </div>

        <div class="rename-box">
          <div class="modal-section-title" style="margin-bottom:0;">${esc(t("rename_title"))}</div>
          <div class="rename-row">
            <input type="text" id="rename-input" class="rename-input" value="${esc(d.alias || d.hostname || "")}" placeholder="${esc(t("rename_placeholder"))}" maxlength="48">
            <button id="btn-rename-save" class="btn-primary">${esc(t("save"))}</button>
          </div>
          <div class="icon-picker" id="icon-picker">${iconOpts}</div>
        </div>
      `;

      renderStackedBarChart($("modal-chart"), $("modal-peak"), $("modal-tip"), data.timeline || [], data.period);

      // Instant Wi-Fi Kick button
      const kickBtn = $("btn-kick-dev");
      if (kickBtn) {
        kickBtn.addEventListener("click", async () => {
          try {
            const res = await apiGet({ action: "kick", mac: d.mac });
            showToast(res.ok ? t("kicked_ok") : t("kick_offline"));
            loadSummary();
            if (state.tab === "live") loadLive();
          } catch (e) { console.error(e); }
        });
      }

      // Control sub-tabs switching
      $("ctrl-tabs").querySelectorAll(".ctrl-tab").forEach((btn) => {
        btn.addEventListener("click", () => {
          const tab = btn.dataset.ctrlTab;
          state.activeCtrlTab = tab;
          $("ctrl-tabs").querySelectorAll(".ctrl-tab").forEach((b) => b.classList.toggle("active", b === btn));
          ["block", "speed", "quota", "schedule"].forEach((p) => {
            const pe = $("pane-" + p);
            if (pe) pe.classList.toggle("active", p === tab);
          });
        });
      });

      // Speed preset buttons
      $("speed-presets").querySelectorAll(".preset-btn").forEach((btn) => {
        btn.addEventListener("click", () => {
          const dl = Number(btn.dataset.dl) || 0;
          const ul = Number(btn.dataset.ul) || 0;
          if (dl >= 1024) { $("spd-dl-val").value = dl / 1024; $("spd-dl-unit").value = "mbps"; }
          else { $("spd-dl-val").value = dl; $("spd-dl-unit").value = "kbps"; }
          if (ul >= 1024) { $("spd-ul-val").value = ul / 1024; $("spd-ul-unit").value = "mbps"; }
          else { $("spd-ul-val").value = ul; $("spd-ul-unit").value = "kbps"; }
        });
      });

      // Quota exceed action toggle (show/hide throttle speed selector)
      $("qta-exceed").addEventListener("change", (e) => {
        $("qta-throttle-wrap").classList.toggle("hidden", e.target.value !== "throttle");
      });

      // App chip selection toggling
      $("fw-app-chips").querySelectorAll(".app-chip").forEach((chip) => {
        chip.addEventListener("click", () => {
          const aid = chip.dataset.appId;
          if (selectedApps.has(aid)) selectedApps.delete(aid);
          else selectedApps.add(aid);
          chip.classList.toggle("selected", selectedApps.has(aid));
        });
      });

      const refreshAfterRule = () => {
        showToast(t("rule_saved"));
        loadSummary();
        loadRules();
        openDeviceModal(d.mac);
      };

      // Full Internet Block button
      $("btn-fw-block-net").addEventListener("click", async () => {
        const chosenNet = $("fw-net-sel").value || "all";
        try {
          await apiGet({
            action: "save_rule",
            macs: (d.macs || [d.mac]).join(","),
            label: d.name,
            network: chosenNet,
            type: "internet",
            enabled: "1",
          });
          refreshAfterRule();
        } catch (e) { console.error(e); }
      });

      // Apps & Websites Block button
      $("btn-fw-block-apps").addEventListener("click", async () => {
        const chosenNet = $("fw-net-sel").value || "all";
        const appsStr = Array.from(selectedApps).join(",");
        const domStr = $("fw-custom-domains").value.trim();
        if (!appsStr && !domStr) {
          showToast(t("select_apps_first"));
          return;
        }
        try {
          await apiGet({
            action: "save_rule",
            macs: (d.macs || [d.mac]).join(","),
            label: d.name,
            network: chosenNet,
            type: "apps",
            apps: appsStr,
            domains: domStr,
            enabled: "1",
          });
          refreshAfterRule();
        } catch (e) { console.error(e); }
      });

      // Apply Speed Limit button
      $("btn-ctrl-speed").addEventListener("click", async () => {
        const chosenNet = $("fw-net-sel").value || "all";
        const dlRaw = parseFloat($("spd-dl-val").value) || 0;
        const ulRaw = parseFloat($("spd-ul-val").value) || 0;
        const dlKbps = Math.round($("spd-dl-unit").value === "mbps" ? dlRaw * 1024 : dlRaw);
        const ulKbps = Math.round($("spd-ul-unit").value === "mbps" ? ulRaw * 1024 : ulRaw);
        if (dlKbps <= 0 && ulKbps <= 0) {
          showToast(t("invalid_speed"));
          return;
        }
        try {
          await apiGet({
            action: "save_rule",
            macs: (d.macs || [d.mac]).join(","),
            label: d.name,
            network: chosenNet,
            type: "speed",
            dl_kbps: String(dlKbps),
            ul_kbps: String(ulKbps),
            enabled: "1",
          });
          refreshAfterRule();
        } catch (e) { console.error(e); }
      });

      // Apply Data Quota button
      $("btn-ctrl-quota").addEventListener("click", async () => {
        const chosenNet = $("fw-net-sel").value || "all";
        const qVal = parseFloat($("qta-val").value) || 0;
        const limitMb = Math.round($("qta-unit").value === "gb" ? qVal * 1024 : qVal);
        if (limitMb < 1) {
          showToast(t("invalid_quota"));
          return;
        }
        try {
          await apiGet({
            action: "save_rule",
            macs: (d.macs || [d.mac]).join(","),
            label: d.name,
            network: chosenNet,
            type: "quota",
            quota_period: $("qta-period").value || "day",
            limit_mb: String(limitMb),
            on_exceed: $("qta-exceed").value || "block",
            throttle_kbps: $("qta-throttle-kbps").value || "512",
            enabled: "1",
          });
          refreshAfterRule();
        } catch (e) { console.error(e); }
      });

      // Apply Time Schedule button
      $("btn-ctrl-sched").addEventListener("click", async () => {
        const chosenNet = $("fw-net-sel").value || "all";
        const st = ($("sch-start").value || "").trim();
        const en = ($("sch-end").value || "").trim();
        if (!st || !en || st === en) {
          showToast(t("invalid_sched"));
          return;
        }
        try {
          await apiGet({
            action: "save_rule",
            macs: (d.macs || [d.mac]).join(","),
            label: d.name,
            network: chosenNet,
            type: "schedule",
            start_time: st,
            end_time: en,
            enabled: "1",
          });
          refreshAfterRule();
        } catch (e) { console.error(e); }
      });

      // Existing rule toggle / delete buttons inside modal
      bindRuleActionButtons($("dev-active-rules"), () => {
        loadSummary();
        loadRules();
        openDeviceModal(d.mac);
      });

      // Merge device button
      const mergeBtn = $("btn-merge-apply");
      if (mergeBtn) {
        mergeBtn.addEventListener("click", async () => {
          const targetMac = $("sel-merge-target").value;
          if (!targetMac) return;
          try {
            await apiGet({ action: "merge", mac: d.mac, target_mac: targetMac });
            showToast(t("merged_ok"));
            loadSummary();
            openDeviceModal(targetMac);
          } catch (e) { console.error(e); }
        });
      }

      // Unmerge MAC buttons
      $("modal-body").querySelectorAll(".btn-unmerge-mac").forEach((btn) => {
        btn.addEventListener("click", async () => {
          try {
            await apiGet({ action: "unmerge", mac: btn.dataset.unmerge });
            showToast(t("unmerged_ok"));
            loadSummary();
            closeModal();
          } catch (e) { console.error(e); }
        });
      });

      $("icon-picker").querySelectorAll(".icon-opt").forEach((btn) => {
        btn.addEventListener("click", () => {
          state.selectedModalIcon = btn.dataset.icon;
          $("icon-picker").querySelectorAll(".icon-opt").forEach((b) => b.classList.toggle("active", b === btn));
        });
      });

      $("btn-rename-save").addEventListener("click", async () => {
        const newName = $("rename-input").value.trim();
        try {
          await apiGet({
            action: "rename",
            mac: d.mac,
            name: newName,
            icon: state.selectedModalIcon
          });
          showToast(t("saved"));
          $("modal-name").textContent = newName || d.hostname || d.mac.toUpperCase();
          loadSummary();
          if (state.tab === "live") loadLive();
        } catch (e) {
          console.error(e);
        }
      });
    } catch (e) {
      $("modal-body").innerHTML = `<div class="empty-state">Error loading device</div>`;
    }
  }

  function closeModal() {
    $("device-modal").classList.add("hidden");
    state.selectedModalMac = null;
  }

  // ==================== RULES / CONTROL TAB ====================
  function formatRuleNet(net, availNets) {
    if (!net || net === "all") return t("all_nets");
    const found = (availNets || []).find((n) => n.name === net);
    return found ? (found.short_label ? `${found.short_label} (${found.name})` : found.label) : net;
  }

  function formatQuotaPeriod(qp) {
    if (qp === "week") return t("q_week");
    if (qp === "month") return t("q_month");
    return t("q_day");
  }

  function formatRuleDetails(r, catalog, dyn) {
    if (r.type === "internet") {
      return `<span class="net-chip block-chip">🚫 ${esc(t("full_internet_block"))}</span>`;
    }
    if (r.type === "speed") {
      const parts = [];
      if (r.dl_kbps > 0) parts.push("↓ " + fmtKbps(r.dl_kbps));
      if (r.ul_kbps > 0) parts.push("↑ " + fmtKbps(r.ul_kbps));
      return `<span class="net-chip speed-chip">⚡ ${esc(parts.join("  "))}</span>`;
    }
    if (r.type === "quota") {
      const st = dyn && dyn[r.id];
      const limBytes = (st && st.limit_bytes) || ((Number(r.limit_mb) || 0) * 1048576);
      const pct = st ? Math.round(st.pct || 0) : 0;
      const exceeded = st && st.enforced;
      const cls = exceeded ? " exceeded" : (pct >= 80 ? " warn" : "");
      const actChip = r.on_exceed === "throttle"
        ? `<span class="net-chip speed-chip">→ ${esc(fmtKbps(r.throttle_kbps || 512))}</span>`
        : `<span class="net-chip block-chip">→ 🚫</span>`;
      return `
        <span class="net-chip quota-chip${cls}">📊 ${esc(formatQuotaPeriod(r.quota_period))} • ${esc(fmtBytes(limBytes))}</span>
        ${actChip}
        ${exceeded ? `<span class="net-chip block-chip">${esc(t("quota_exceeded_lbl"))}</span>` : ""}`;
    }
    if (r.type === "schedule") {
      const st = dyn && dyn[r.id];
      const enforced = st && st.enforced;
      return `
        <span class="net-chip sched-chip${enforced ? " enforced" : ""}">⏰ ${esc(r.start_time || "")} — ${esc(r.end_time || "")}</span>
        <span class="net-chip ${enforced ? "block-chip" : "ip-chip"}">${esc(enforced ? t("sched_enforced_lbl") : t("sched_waiting_lbl"))}</span>`;
    }
    const chips = [];
    const byId = {};
    (catalog || []).forEach((a) => { byId[a.id] = a; });
    (r.apps || []).forEach((aid) => {
      const a = byId[aid];
      const lbl = a ? (state.lang === "ar" ? a.ar : a.en) : aid;
      chips.push(`<span class="net-chip appblock-chip">${esc(lbl)}</span>`);
    });
    (r.domains || []).forEach((dom) => {
      chips.push(`<span class="net-chip ip-chip">${esc(dom)}</span>`);
    });
    return chips.join("");
  }

  function renderQuotaProgress(r, dyn) {
    if (r.type !== "quota") return "";
    const st = dyn && dyn[r.id];
    const used = (st && st.used_bytes) || 0;
    const lim = (st && st.limit_bytes) || ((Number(r.limit_mb) || 0) * 1048576);
    const pct = st ? Number(st.pct || 0) : (lim > 0 ? (used / lim) * 100 : 0);
    const barW = Math.min(100, Math.max(0, pct));
    const cls = (st && st.enforced) || pct >= 100 ? " exceeded" : (pct >= 80 ? " warn" : "");
    return `
      <div class="quota-bar-wrap">
        <div class="quota-bar-meta">
          <span>${esc(fmtBytes(used))} / ${esc(fmtBytes(lim))}</span>
          <span>${pct.toFixed(1)}%</span>
        </div>
        <div class="quota-bar-track">
          <div class="quota-bar-fill${cls}" style="width:${barW.toFixed(1)}%"></div>
        </div>
      </div>`;
  }

  function renderRuleMiniRow(r, catalog, availNets, dyn) {
    const enabled = r.enabled !== false;
    return `
      <div class="rule-card${enabled ? "" : " disabled"}" style="padding:10px;">
        <div class="rule-head">
          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
            <span class="net-chip">${esc(formatRuleNet(r.network, availNets))}</span>
            ${formatRuleDetails(r, catalog, dyn)}
          </div>
          <div class="rule-actions">
            <button type="button" class="mini-btn${enabled ? " on" : ""} btn-rule-toggle" data-rule-id="${esc(r.id)}">${esc(enabled ? t("rule_active") : t("rule_paused"))}</button>
            <button type="button" class="mini-btn del btn-rule-del" data-rule-id="${esc(r.id)}">✕</button>
          </div>
        </div>
        ${renderQuotaProgress(r, dyn)}
      </div>`;
  }

  function bindRuleActionButtons(container, onDone) {
    if (!container) return;
    container.querySelectorAll(".btn-rule-toggle").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          await apiGet({ action: "toggle_rule", id: btn.dataset.ruleId });
          showToast(t("rule_toggled"));
          if (onDone) onDone();
        } catch (e) { console.error(e); }
      });
    });
    container.querySelectorAll(".btn-rule-del").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          await apiGet({ action: "delete_rule", id: btn.dataset.ruleId });
          showToast(t("rule_deleted"));
          if (onDone) onDone();
        } catch (e) { console.error(e); }
      });
    });
  }

  async function loadRules() {
    try {
      const data = await apiGet({ action: "rules" });
      state.rulesData = data;
      renderRulesTab(data);
    } catch (e) { console.error("loadRules error:", e); }
  }

  function renderRandomMacGuard(data) {
    const card = $("random-mac-guard-card");
    if (!card || !data) return;
    const g = data.random_mac_guard || { enabled: false, network: "all", online_random_count: 0, online_random_macs: [], kicked_total: 0 };
    const enabled = g.enabled === true;
    const curNet = g.network || "all";
    const availNets = data.avail_nets || [];
    const onlineRand = g.online_random_macs || [];
    const affectedRand = curNet === "all" ? onlineRand : onlineRand.filter((x) => x.network === curNet);

    card.className = "rm-guard-card" + (enabled ? " active" : "");
    const netOptions = [
      `<option value="all"${curNet === "all" ? " selected" : ""}>${esc(t("all_nets"))}</option>`,
      ...availNets.map((n) => `<option value="${esc(n.name)}"${curNet === n.name ? " selected" : ""}>${esc(n.label || n.name)}</option>`),
    ].join("");

    const metaChips = [];
    if (enabled) {
      metaChips.push(`<span class="net-chip" style="border-color:rgba(239,68,68,0.45);color:#f87171;">🛡️ ${esc(g.daemon_running ? "Real-Time" : "Active")}</span>`);
    }
    if ((g.kicked_total || 0) > 0) {
      metaChips.push(`<span class="net-chip">🚫 ${Number(g.kicked_total)} ${esc(t("rm_guard_kicked"))}</span>`);
    }
    if (affectedRand.length > 0) {
      metaChips.push(`<span class="net-chip rand-chip">🎲 ${affectedRand.length} ${esc(t("rm_guard_online"))}</span>`);
    }

    card.innerHTML = `
      <div class="rm-guard-head">
        <div class="rm-guard-title">🎲 ${esc(t("rm_guard_title"))}</div>
        <button type="button" id="btn-rm-guard-toggle" class="rm-guard-btn${enabled ? " on" : ""}">${esc(enabled ? t("rm_guard_on") : t("rm_guard_off"))}</button>
      </div>
      <div class="rm-guard-desc">${esc(t("rm_guard_desc"))}</div>
      <div class="rm-guard-controls">
        <select id="sel-rm-guard-net" class="glass-select">${netOptions}</select>
      </div>
      ${metaChips.length ? `<div class="rm-guard-meta">${metaChips.join("")}</div>` : ""}
    `;

    const applyGuard = async (nextEnabled, nextNet) => {
      if (nextEnabled) {
        const hits = nextNet === "all" ? onlineRand : onlineRand.filter((x) => x.network === nextNet);
        if (hits.length > 0) {
          const listStr = hits.slice(0, 4).map((x) => x.name || x.mac).join(", ");
          const msg = t("rm_guard_confirm").replace("{n}", String(hits.length)).replace("{list}", listStr);
          if (!window.confirm(msg)) {
            renderRandomMacGuard(state.rulesData);
            return;
          }
        }
      }
      try {
        const res = await apiGet({
          action: "set_random_mac_guard",
          enabled: nextEnabled ? "1" : "0",
          network: nextNet || "all",
        });
        if (res && res.ok) {
          showToast(nextEnabled ? t("rm_guard_saved_on") : t("rm_guard_saved_off"));
          await loadRules();
          loadSummary();
        }
      } catch (e) {
        showToast("Error: " + (e.message || e));
      }
    };

    const btn = $("btn-rm-guard-toggle");
    const sel = $("sel-rm-guard-net");
    if (btn) btn.addEventListener("click", () => applyGuard(!enabled, sel ? sel.value : curNet));
    if (sel) sel.addEventListener("change", () => {
      if (enabled) applyGuard(true, sel.value);
      else if (state.rulesData && state.rulesData.random_mac_guard) {
        state.rulesData.random_mac_guard.network = sel.value;
        renderRandomMacGuard(state.rulesData);
      }
    });
  }

  function renderRulesTab(data) {
    renderRandomMacGuard(data);
    const listEl = $("rules-list");
    if (!listEl || !data) return;
    const blocks = data.blocks || [];
    const dyn = data.dynamic_state || {};
    $("rules-count").textContent = blocks.length;
    if (blocks.length === 0) {
      listEl.innerHTML = `<div class="empty-state">${esc(t("no_rules"))}</div>`;
      return;
    }
    listEl.innerHTML = blocks.map((r) => {
      const enabled = r.enabled !== false;
      const netLbl = formatRuleNet(r.network, data.avail_nets);
      return `
        <div class="rule-card${enabled ? "" : " disabled"}">
          <div class="rule-head">
            <span class="rule-title">${esc(r.label || (r.macs && r.macs[0]) || "—")}</span>
            <div class="rule-actions">
              <button type="button" class="mini-btn${enabled ? " on" : ""} btn-rule-toggle" data-rule-id="${esc(r.id)}">${esc(enabled ? t("rule_active") : t("rule_paused"))}</button>
              <button type="button" class="mini-btn del btn-rule-del" data-rule-id="${esc(r.id)}">${esc(t("delete_btn"))}</button>
            </div>
          </div>
          <div class="dev-badges" style="margin-bottom:0;">
            <span class="net-chip">🌐 ${esc(netLbl)}</span>
            ${formatRuleDetails(r, data.app_catalog, dyn)}
            <span class="net-chip ip-chip">${(r.macs || []).length} MAC</span>
          </div>
          ${renderQuotaProgress(r, dyn)}
        </div>`;
    }).join("");

    bindRuleActionButtons(listEl, () => {
      loadRules();
      loadSummary();
    });
  }

  // ==================== MULTI-DEVICE ADD RULE MODAL ====================
  function closeAddRuleModal() {
    $("add-rule-modal").classList.add("hidden");
  }

  async function openAddRuleModal() {
    $("add-rule-modal").classList.remove("hidden");
    $("add-rule-body").innerHTML = `<div class="empty-state">...</div>`;
    try {
      if (!state.summary) {
        state.summary = await apiGet({ action: "summary", period: state.period || "day", net: "all" });
      }
      if (!state.rulesData) {
        state.rulesData = await apiGet({ action: "rules" });
      }
    } catch (e) {
      $("add-rule-body").innerHTML = `<div class="empty-state">Error</div>`;
      return;
    }

    const devices = (state.summary && state.summary.devices) || [];
    const availNets = (state.rulesData && state.rulesData.avail_nets) || (state.summary && state.summary.networks) || [];
    const appCatalog = (state.rulesData && state.rulesData.app_catalog) || [];

    const selectedDevs = new Set(); // device.mac
    const selectedApps = new Set();
    let filterNet = "all";
    let filterQuery = "";
    let ruleType = "internet";

    const netOptsHtml = `<option value="all">${esc(t("all_nets"))}</option>` +
      availNets.map((n) => `<option value="${esc(n.name)}">${esc(n.label || n.name)}</option>`).join("");

    const netChipsHtml = `<button type="button" class="bulk-chip active" data-net="all">${esc(t("all_nets"))}</button>` +
      availNets.map((n) => `<button type="button" class="bulk-chip" data-net="${esc(n.name)}">${esc(n.short_label || n.label || n.name)}</button>`).join("");

    const appChipsHtml = appCatalog.map((a) => {
      const lbl = state.lang === "ar" ? a.ar : a.en;
      return `<button type="button" class="app-chip" data-app-id="${esc(a.id)}">${esc(lbl)}</button>`;
    }).join("");

    $("add-rule-body").innerHTML = `
      <div class="bulk-section">
        <div class="bulk-head">
          <span class="bulk-title">${esc(t("select_devices"))}</span>
          <span id="bulk-sel-count" class="bulk-count-badge">${esc(t("selected_count").replace("{n}", "0"))}</span>
        </div>
        <input type="text" id="bulk-dev-search" class="bulk-search" placeholder="${esc(t("bulk_search_ph"))}" autocomplete="off">
        <div class="bulk-toolbar">
          <div class="bulk-net-chips" id="bulk-net-chips">${netChipsHtml}</div>
          <div class="bulk-sel-actions">
            <button type="button" id="bulk-sel-all" class="mini-btn on">${esc(t("select_all"))}</button>
            <button type="button" id="bulk-sel-clear" class="mini-btn">${esc(t("clear_sel"))}</button>
          </div>
        </div>
        <div id="bulk-dev-list" class="bulk-dev-list"></div>
      </div>

      <div class="bulk-section">
        <div class="ctrl-grid-2">
          <div class="ctrl-field">
            <label for="bulk-label">${esc(t("rule_name_opt"))}</label>
            <input type="text" id="bulk-label" class="bulk-search" placeholder="${esc(t("rule_name_ph"))}" maxlength="48">
          </div>
          <div class="ctrl-field">
            <label for="bulk-net-sel">${esc(t("ctrl_net_label"))}</label>
            <select id="bulk-net-sel" class="glass-select" style="padding:8px 10px;font-size:12.5px;">${netOptsHtml}</select>
          </div>
        </div>

        <div class="bulk-title">${esc(t("rule_type_lbl"))}</div>
        <div class="bulk-type-tabs" id="bulk-type-tabs">
          <button type="button" class="bulk-type-tab active" data-type="internet">${esc(t("t_internet"))}</button>
          <button type="button" class="bulk-type-tab" data-type="apps">${esc(t("t_apps"))}</button>
          <button type="button" class="bulk-type-tab" data-type="speed">${esc(t("t_speed"))}</button>
          <button type="button" class="bulk-type-tab" data-type="quota">${esc(t("t_quota"))}</button>
          <button type="button" class="bulk-type-tab" data-type="schedule">${esc(t("t_sched"))}</button>
        </div>

        <div class="bulk-pane active" id="bpane-internet">
          <div style="font-size:12px;color:var(--text-dim);">${esc(t("block_net_desc"))}</div>
        </div>

        <div class="bulk-pane" id="bpane-apps">
          <div class="app-chips-grid" id="bulk-app-chips">${appChipsHtml}</div>
          <input type="text" id="bulk-custom-domains" class="custom-dom-input" placeholder="${esc(t("custom_dom_ph"))}" style="width:100%;">
        </div>

        <div class="bulk-pane" id="bpane-speed">
          <div class="ctrl-grid-2">
            <div class="ctrl-field">
              <label for="bspd-dl-val">↓ ${esc(t("dl_limit"))}</label>
              <div class="ctrl-input-group">
                <input type="number" id="bspd-dl-val" min="0" step="0.5" placeholder="0">
                <select id="bspd-dl-unit"><option value="mbps">Mbps</option><option value="kbps">Kbps</option></select>
              </div>
            </div>
            <div class="ctrl-field">
              <label for="bspd-ul-val">↑ ${esc(t("ul_limit"))}</label>
              <div class="ctrl-input-group">
                <input type="number" id="bspd-ul-val" min="0" step="0.5" placeholder="0">
                <select id="bspd-ul-unit"><option value="mbps">Mbps</option><option value="kbps">Kbps</option></select>
              </div>
            </div>
          </div>
          <div class="preset-row" id="bulk-speed-presets">
            <button type="button" class="preset-btn" data-dl="512" data-ul="512">512K / 512K</button>
            <button type="button" class="preset-btn" data-dl="1024" data-ul="512">1M / 512K</button>
            <button type="button" class="preset-btn" data-dl="2048" data-ul="1024">2M / 1M</button>
            <button type="button" class="preset-btn" data-dl="5120" data-ul="2048">5M / 2M</button>
            <button type="button" class="preset-btn" data-dl="10240" data-ul="5120">10M / 5M</button>
          </div>
          <div style="font-size:11px;color:var(--text-muted);">${esc(t("speed_hint"))}</div>
        </div>

        <div class="bulk-pane" id="bpane-quota">
          <div class="ctrl-grid-2">
            <div class="ctrl-field">
              <label for="bqta-period">${esc(t("quota_period"))}</label>
              <select id="bqta-period" class="glass-select" style="padding:8px 10px;font-size:12.5px;">
                <option value="day">${esc(t("q_day"))}</option>
                <option value="week">${esc(t("q_week"))}</option>
                <option value="month">${esc(t("q_month"))}</option>
              </select>
            </div>
            <div class="ctrl-field">
              <label for="bqta-val">${esc(t("quota_limit"))}</label>
              <div class="ctrl-input-group">
                <input type="number" id="bqta-val" min="1" step="0.5" value="2">
                <select id="bqta-unit"><option value="gb">GB</option><option value="mb">MB</option></select>
              </div>
            </div>
          </div>
          <div class="ctrl-grid-2">
            <div class="ctrl-field">
              <label for="bqta-exceed">${esc(t("on_exceed"))}</label>
              <select id="bqta-exceed" class="glass-select" style="padding:8px 10px;font-size:12.5px;">
                <option value="block">${esc(t("exceed_block"))}</option>
                <option value="throttle">${esc(t("exceed_throttle"))}</option>
              </select>
            </div>
            <div class="ctrl-field hidden" id="bqta-throttle-wrap">
              <label for="bqta-throttle-kbps">${esc(t("throttle_speed"))}</label>
              <select id="bqta-throttle-kbps" class="glass-select" style="padding:8px 10px;font-size:12.5px;direction:ltr;">
                <option value="256">256 Kbps</option>
                <option value="512" selected>512 Kbps</option>
                <option value="1024">1 Mbps</option>
                <option value="2048">2 Mbps</option>
              </select>
            </div>
          </div>
        </div>

        <div class="bulk-pane" id="bpane-schedule">
          <div class="ctrl-grid-2">
            <div class="ctrl-field">
              <label for="bsch-start">${esc(t("sched_start"))}</label>
              <input type="time" id="bsch-start" class="time-input" value="23:00">
            </div>
            <div class="ctrl-field">
              <label for="bsch-end">${esc(t("sched_end"))}</label>
              <input type="time" id="bsch-end" class="time-input" value="06:00">
            </div>
          </div>
          <div style="font-size:11.5px;color:var(--text-muted);">${esc(t("sched_hint"))}</div>
        </div>

        <button type="button" id="btn-bulk-submit" class="btn-add-rule-main" style="margin-top:4px;">${esc(t("apply_rule_empty"))}</button>
      </div>
    `;

    const getFilteredDevices = () => {
      const q = filterQuery.trim().toLowerCase();
      return devices.filter((d) => {
        if (filterNet !== "all") {
          const dn = d.current_net || d.primary_net || "";
          const hasNet = (dn === filterNet) || (d.by_net && d.by_net[filterNet] > 0);
          if (!hasNet) return false;
        }
        if (q) {
          const hay = `${d.name || ""} ${d.hostname || ""} ${d.ip || ""} ${d.mac || ""} ${(d.macs || []).join(" ")}`.toLowerCase();
          if (!hay.includes(q)) return false;
        }
        return true;
      });
    };

    const updateSelectionUI = () => {
      const n = selectedDevs.size;
      $("bulk-sel-count").textContent = t("selected_count").replace("{n}", String(n));
      $("btn-bulk-submit").textContent = n > 0
        ? t("apply_rule_btn").replace("{n}", String(n))
        : t("apply_rule_empty");
    };

    const renderBulkDeviceList = () => {
      const listEl = $("bulk-dev-list");
      const filtered = getFilteredDevices();
      if (filtered.length === 0) {
        listEl.innerHTML = `<div class="empty-state" style="padding:14px;">${esc(t("no_devices"))}</div>`;
        return;
      }
      listEl.innerHTML = filtered.map((d) => {
        const isSel = selectedDevs.has(d.mac);
        const netTag = d.current_ssid || d.current_net || d.primary_net || "";
        const sub = [d.ip || "", netTag, (d.mac || "").toUpperCase()].filter(Boolean).join(" • ");
        return `
          <div class="bulk-dev-row${isSel ? " selected" : ""}" data-mac="${esc(d.mac)}">
            <div class="bulk-dev-check">${isSel ? "✓" : ""}</div>
            <div class="bulk-dev-dot${d.online ? " online" : ""}"></div>
            <div class="bulk-dev-info">
              <div class="bulk-dev-name">${esc(d.name || d.mac)}</div>
              <div class="bulk-dev-sub">${esc(sub)}</div>
            </div>
          </div>`;
      }).join("");
      listEl.querySelectorAll(".bulk-dev-row").forEach((row) => {
        row.addEventListener("click", () => {
          const m = row.dataset.mac;
          if (selectedDevs.has(m)) selectedDevs.delete(m);
          else selectedDevs.add(m);
          row.classList.toggle("selected", selectedDevs.has(m));
          row.querySelector(".bulk-dev-check").textContent = selectedDevs.has(m) ? "✓" : "";
          updateSelectionUI();
        });
      });
    };

    renderBulkDeviceList();
    updateSelectionUI();

    $("bulk-dev-search").addEventListener("input", (e) => {
      filterQuery = e.target.value;
      renderBulkDeviceList();
    });

    $("bulk-net-chips").querySelectorAll(".bulk-chip").forEach((chip) => {
      chip.addEventListener("click", () => {
        filterNet = chip.dataset.net;
        $("bulk-net-chips").querySelectorAll(".bulk-chip").forEach((c) => c.classList.toggle("active", c === chip));
        renderBulkDeviceList();
      });
    });

    $("bulk-sel-all").addEventListener("click", () => {
      getFilteredDevices().forEach((d) => selectedDevs.add(d.mac));
      renderBulkDeviceList();
      updateSelectionUI();
    });

    $("bulk-sel-clear").addEventListener("click", () => {
      selectedDevs.clear();
      renderBulkDeviceList();
      updateSelectionUI();
    });

    $("bulk-type-tabs").querySelectorAll(".bulk-type-tab").forEach((tab) => {
      tab.addEventListener("click", () => {
        ruleType = tab.dataset.type;
        $("bulk-type-tabs").querySelectorAll(".bulk-type-tab").forEach((x) => x.classList.toggle("active", x === tab));
        ["internet", "apps", "speed", "quota", "schedule"].forEach((p) => {
          $("bpane-" + p).classList.toggle("active", p === ruleType);
        });
      });
    });

    $("bulk-app-chips").querySelectorAll(".app-chip").forEach((chip) => {
      chip.addEventListener("click", () => {
        const aid = chip.dataset.appId;
        if (selectedApps.has(aid)) selectedApps.delete(aid);
        else selectedApps.add(aid);
        chip.classList.toggle("selected", selectedApps.has(aid));
      });
    });

    $("bulk-speed-presets").querySelectorAll(".preset-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        const dl = Number(btn.dataset.dl) || 0;
        const ul = Number(btn.dataset.ul) || 0;
        if (dl >= 1024) { $("bspd-dl-val").value = dl / 1024; $("bspd-dl-unit").value = "mbps"; }
        else { $("bspd-dl-val").value = dl; $("bspd-dl-unit").value = "kbps"; }
        if (ul >= 1024) { $("bspd-ul-val").value = ul / 1024; $("bspd-ul-unit").value = "mbps"; }
        else { $("bspd-ul-val").value = ul; $("bspd-ul-unit").value = "kbps"; }
      });
    });

    $("bqta-exceed").addEventListener("change", (e) => {
      $("bqta-throttle-wrap").classList.toggle("hidden", e.target.value !== "throttle");
    });

    $("btn-bulk-submit").addEventListener("click", async () => {
      if (selectedDevs.size === 0) {
        showToast(t("select_device_first"));
        return;
      }
      const chosenDevs = devices.filter((d) => selectedDevs.has(d.mac));
      const macSet = new Set();
      chosenDevs.forEach((d) => {
        (d.macs && d.macs.length ? d.macs : [d.mac]).forEach((m) => macSet.add(m));
      });
      const rawLabel = $("bulk-label").value.trim();
      let label = rawLabel;
      if (!label) {
        if (chosenDevs.length === 1) {
          label = chosenDevs[0].name || chosenDevs[0].mac;
        } else {
          const previewNames = chosenDevs.slice(0, 2).map((d) => d.name || d.mac).join("، ");
          label = state.lang === "ar"
            ? `${chosenDevs.length} أجهزة (${previewNames}${chosenDevs.length > 2 ? "..." : ""})`
            : `${chosenDevs.length} devices (${previewNames}${chosenDevs.length > 2 ? "..." : ""})`;
        }
      }

      const params = {
        action: "save_rule",
        new_rule: "1",
        macs: Array.from(macSet).join(","),
        label,
        network: $("bulk-net-sel").value || "all",
        type: ruleType,
        enabled: "1",
      };

      if (ruleType === "apps") {
        const appsStr = Array.from(selectedApps).join(",");
        const domStr = $("bulk-custom-domains").value.trim();
        if (!appsStr && !domStr) { showToast(t("select_apps_first")); return; }
        params.apps = appsStr;
        params.domains = domStr;
      } else if (ruleType === "speed") {
        const dlRaw = parseFloat($("bspd-dl-val").value) || 0;
        const ulRaw = parseFloat($("bspd-ul-val").value) || 0;
        const dlKbps = Math.round($("bspd-dl-unit").value === "mbps" ? dlRaw * 1024 : dlRaw);
        const ulKbps = Math.round($("bspd-ul-unit").value === "mbps" ? ulRaw * 1024 : ulRaw);
        if (dlKbps <= 0 && ulKbps <= 0) { showToast(t("invalid_speed")); return; }
        params.dl_kbps = String(dlKbps);
        params.ul_kbps = String(ulKbps);
      } else if (ruleType === "quota") {
        const qVal = parseFloat($("bqta-val").value) || 0;
        const limitMb = Math.round($("bqta-unit").value === "gb" ? qVal * 1024 : qVal);
        if (limitMb < 1) { showToast(t("invalid_quota")); return; }
        params.quota_period = $("bqta-period").value || "day";
        params.limit_mb = String(limitMb);
        params.on_exceed = $("bqta-exceed").value || "block";
        params.throttle_kbps = $("bqta-throttle-kbps").value || "512";
      } else if (ruleType === "schedule") {
        const st = ($("bsch-start").value || "").trim();
        const en = ($("bsch-end").value || "").trim();
        if (!st || !en || st === en) { showToast(t("invalid_sched")); return; }
        params.start_time = st;
        params.end_time = en;
      }

      try {
        $("btn-bulk-submit").disabled = true;
        await apiGet(params);
        showToast(t("rule_saved"));
        closeAddRuleModal();
        loadRules();
        loadSummary();
      } catch (e) {
        console.error(e);
      } finally {
        const b = $("btn-bulk-submit");
        if (b) b.disabled = false;
      }
    });
  }

  // ==================== ALERTS CENTER MODAL ====================
  function fmtAlertTime(ts) {
    if (!ts) return "";
    const dt = new Date(Number(ts) * 1000);
    const loc = state.lang === "ar" ? "ar-EG" : "en-US";
    return dt.toLocaleString(loc, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
  }

  async function openAlertsModal() {
    $("alerts-modal").classList.remove("hidden");
    $("alerts-list").innerHTML = `<div class="empty-state">...</div>`;
    try {
      const data = await apiGet({ action: "alerts" });
      renderAlertsList(data.alerts || []);
      if ((data.unread || 0) > 0) {
        apiGet({ action: "alerts_read" }).catch(() => {});
        updateAlertsBadge(0);
      }
    } catch (e) {
      $("alerts-list").innerHTML = `<div class="empty-state">Error</div>`;
    }
  }

  function closeAlertsModal() {
    $("alerts-modal").classList.add("hidden");
  }

  function renderAlertsList(alerts) {
    const el = $("alerts-list");
    if (!alerts || alerts.length === 0) {
      el.innerHTML = `<div class="empty-state">${esc(t("no_alerts"))}</div>`;
      return;
    }
    el.innerHTML = alerts.map((a) => {
      let icon = "🔔", title = "", sub = "";
      if (a.type === "new_device") {
        icon = "📱";
        title = `${t("al_new_device")}: ${a.name || a.mac || ""}`;
        sub = [a.ssid ? `📶 ${a.ssid}` : "", a.band || "", a.network || "", a.mac ? a.mac.toUpperCase() : ""].filter(Boolean).join(" • ");
      } else if (a.type === "quota_exceeded") {
        icon = "📊";
        title = `${t("al_quota_exceeded")}: ${a.name || a.mac || ""}`;
        const limStr = fmtBytes((Number(a.limit_mb) || 0) * 1048576);
        const actStr = a.action_taken === "throttle" ? t("exceed_throttle") : t("exceed_block");
        sub = `${limStr} • ${a.network || "all"} • ${actStr}`;
      } else if (a.type === "schedule_active") {
        icon = "⏰";
        title = `${t("al_schedule_active")}: ${a.name || a.mac || ""}`;
        sub = `${a.window || ""} • ${a.network || "all"}`;
      } else if (a.type === "random_mac_kicked") {
        icon = "🎲";
        title = `${t("al_random_mac_kicked")}: ${a.name || a.mac || ""}`;
        sub = [a.ssid ? `📶 ${a.ssid}` : "", a.network || "all", a.mac ? a.mac.toUpperCase() : ""].filter(Boolean).join(" • ");
      } else if (a.type === "low_storage") {
        icon = "💾";
        title = t("al_low_storage");
        sub = `${a.use_pct || 0}% • ${fmtBytes((Number(a.avail_kb) || 0) * 1024)} ${t("free_space")}`;
      } else {
        title = a.type || "Alert";
        sub = a.name || a.mac || "";
      }
      return `
        <div class="alert-item${a.read ? "" : " unread"}">
          <div class="alert-icon">${icon}</div>
          <div class="alert-content">
            <div class="alert-title">${esc(title)}</div>
            ${sub ? `<div class="alert-sub">${esc(sub)}</div>` : ""}
            <div class="alert-time">${esc(fmtAlertTime(a.ts))}</div>
          </div>
        </div>`;
    }).join("");
  }

  // ==================== NAVIGATION & EVENTS ====================
  function switchTab(tabName) {
    state.tab = tabName;
    document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach((n) => n.classList.toggle("active", n.dataset.tab === tabName));
    const el = $("tab-" + tabName);
    if (el) el.classList.add("active");
    if (tabName === "live") loadLive();
    if (tabName === "rules") loadRules();
    if (tabName === "usage" || tabName === "networks" || tabName === "settings") loadSummary();
  }

  function bindEvents() {
    document.querySelectorAll(".nav-item").forEach((btn) => {
      btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    $("btn-live-pill").addEventListener("click", () => switchTab("live"));
    $("btn-add-rule").addEventListener("click", openAddRuleModal);
    $("btn-add-rule-close").addEventListener("click", closeAddRuleModal);
    $("add-rule-modal").addEventListener("click", (e) => {
      if (e.target === $("add-rule-modal")) closeAddRuleModal();
    });
    $("btn-alerts").addEventListener("click", openAlertsModal);
    $("btn-alerts-close").addEventListener("click", closeAlertsModal);
    $("alerts-modal").addEventListener("click", (e) => {
      if (e.target === $("alerts-modal")) closeAlertsModal();
    });
    $("btn-alerts-clear").addEventListener("click", async () => {
      try {
        await apiGet({ action: "alerts_clear" });
        updateAlertsBadge(0);
        renderAlertsList([]);
        showToast(t("alerts_cleared"));
      } catch (e) { console.error(e); }
    });

    $("btn-search").addEventListener("click", () => {
      const bar = $("search-bar");
      bar.classList.toggle("hidden");
      if (!bar.classList.contains("hidden")) $("search-input").focus();
    });

    $("btn-search-clear").addEventListener("click", () => {
      state.search = "";
      $("search-input").value = "";
      $("search-bar").classList.add("hidden");
      if (state.summary) renderUsageTab(state.summary);
    });

    $("search-input").addEventListener("input", (e) => {
      state.search = e.target.value;
      if (state.summary) renderUsageTab(state.summary);
    });

    $("sel-period").addEventListener("change", (e) => {
      const val = e.target.value;
      if (val === "custom") {
        openRangeModal(true);
        return;
      }
      state.prevPeriod = val;
      state.period = val;
      loadSummary();
    });

    $("date-label").addEventListener("click", () => {
      if (state.period === "custom") {
        openRangeModal(false);
      }
    });

    $("sel-network").addEventListener("change", (e) => {
      state.net = e.target.value;
      loadSummary();
    });

    $("btn-switch-nlbw").addEventListener("click", () => {
      state.period = "nlbw_month";
      state.prevPeriod = "nlbw_month";
      $("sel-period").value = "nlbw_month";
      loadSummary();
    });

    $("btn-date-prev").addEventListener("click", () => {
      if (state.period === "custom") {
        if (!state.customFrom || !state.customTo) return;
        const span = Math.max(1, daysBetween(state.customFrom, state.customTo) + 1);
        state.customFrom = shiftDate(state.customFrom, -span);
        state.customTo = shiftDate(state.customTo, -span);
        loadSummary();
        return;
      }
      if (!state.date) return;
      if (state.period === "quarter") state.date = shiftDate(state.date, -30);
      else if (state.period === "month") state.date = shiftMonth(state.date, -1);
      else if (state.period === "week") state.date = shiftDate(state.date, -7);
      else state.date = shiftDate(state.date, -1);
      loadSummary();
    });

    $("btn-date-next").addEventListener("click", () => {
      if (state.period === "custom") {
        if (!state.customFrom || !state.customTo || state.customTo >= state.today) return;
        const span = Math.max(1, daysBetween(state.customFrom, state.customTo) + 1);
        let nf = shiftDate(state.customFrom, span);
        let nt = shiftDate(state.customTo, span);
        if (nt > state.today) {
          const diff = daysBetween(state.today, nt);
          nt = state.today;
          nf = shiftDate(nf, -diff);
        }
        state.customFrom = nf;
        state.customTo = nt;
        loadSummary();
        return;
      }
      if (!state.date || state.date >= state.today) return;
      let next = state.date;
      if (state.period === "quarter") next = shiftDate(state.date, 30);
      else if (state.period === "month") next = shiftMonth(state.date, 1);
      else if (state.period === "week") next = shiftDate(state.date, 7);
      else next = shiftDate(state.date, 1);
      if (next > state.today) next = state.today;
      state.date = next;
      loadSummary();
    });

    $("date-picker").addEventListener("change", (e) => {
      const val = e.target.value;
      if (val && val <= (state.today || "9999-12-31")) {
        state.date = val;
        loadSummary();
      }
    });

    // Range Calendar Modal bindings
    $("rng-start-tab").addEventListener("click", () => {
      state.draftStep = "start";
      focusCalendarOn(state.draftFrom);
      renderRangeCalendar();
    });
    $("rng-end-tab").addEventListener("click", () => {
      state.draftStep = "end";
      focusCalendarOn(state.draftTo);
      renderRangeCalendar();
    });
    $("cal-prev").addEventListener("click", () => {
      state.calMonth -= 1;
      if (state.calMonth < 0) { state.calMonth = 11; state.calYear -= 1; }
      renderRangeCalendar();
    });
    $("cal-next").addEventListener("click", () => {
      state.calMonth += 1;
      if (state.calMonth > 11) { state.calMonth = 0; state.calYear += 1; }
      renderRangeCalendar();
    });
    $("btn-range-cancel").addEventListener("click", () => closeRangeModal(false));
    $("btn-range-ok").addEventListener("click", () => closeRangeModal(true));
    $("range-modal").addEventListener("click", (e) => {
      if (e.target === $("range-modal")) closeRangeModal(false);
    });

    const btnPingRef = $("btn-ping-refresh");
    if (btnPingRef) btnPingRef.addEventListener("click", () => loadWanPing(true));
    document.querySelectorAll("[data-ping-target]").forEach((btn) => {
      btn.classList.toggle("active", btn.dataset.pingTarget === state.pingTarget);
      btn.addEventListener("click", () => {
        state.pingTarget = btn.dataset.pingTarget;
        localStorage.setItem("ng_ping_target", state.pingTarget);
        document.querySelectorAll("[data-ping-target]").forEach((b) =>
          b.classList.toggle("active", b.dataset.pingTarget === state.pingTarget)
        );
        loadWanPing(true);
      });
    });
    const btnTok = $("btn-api-token");
    if (btnTok) {
      btnTok.textContent = state.apiToken ? "✓" : (state.lang === "ar" ? "إعداد" : "Set");
      btnTok.addEventListener("click", () => {
        const msg = state.lang === "ar"
          ? "أدخل رمز الحماية (API Token) أو اتركه فارغاً للمسح:"
          : "Enter NetGlass API Token (leave empty to clear):";
        const val = window.prompt(msg, state.apiToken || "");
        if (val !== null) {
          state.apiToken = val.trim();
          if (state.apiToken) localStorage.setItem("ng_api_token", state.apiToken);
          else localStorage.removeItem("ng_api_token");
          btnTok.textContent = state.apiToken ? "✓" : (state.lang === "ar" ? "إعداد" : "Set");
          showToast(t("saved"));
        }
      });
    }

    $("btn-modal-close").addEventListener("click", closeModal);
    $("device-modal").addEventListener("click", (e) => {
      if (e.target === $("device-modal")) closeModal();
    });

    $("btn-hide-router").addEventListener("click", () => {
      state.hideRouter = !state.hideRouter;
      localStorage.setItem("ng_hide_router", state.hideRouter ? "1" : "0");
      $("btn-hide-router").textContent = state.hideRouter ? t("on_txt") : t("off_txt");
      loadSummary();
    });

    $("btn-lang").addEventListener("click", () => {
      state.lang = state.lang === "ar" ? "en" : "ar";
      localStorage.setItem("ng_lang", state.lang);
      applyLang();
      if (state.summary) {
        populateNetworkFilter(state.summary.networks);
        renderUsageTab(state.summary);
        renderNetworksTab(state.summary);
        renderSettingsTab(state.summary);
      }
      if (state.rulesData) renderRulesTab(state.rulesData);
      if (state.live && state.tab === "live") renderLiveTab(state.live);
    });

    $("btn-flush").addEventListener("click", async () => {
      try {
        const res = await apiGet({ action: "flush" });
        if (res.ok) {
          showToast(t("flushed"));
          loadSummary();
        }
      } catch (e) { console.error(e); }
    });

    $("btn-export-csv").addEventListener("click", () => {
      const csvParams = {
        action: "export_csv",
        period: state.period,
        date: state.date || state.today,
        net: state.net
      };
      if (state.period === "custom") {
        csvParams.from = state.customFrom || state.today;
        csvParams.to = state.customTo || state.today;
      }
      const qs = new URLSearchParams(csvParams).toString();
      window.location.href = API + "?" + qs;
    });

    $("btn-refresh-rate").addEventListener("click", () => {
      const idx = REFRESH_OPTIONS.indexOf(state.refreshSec);
      const next = REFRESH_OPTIONS[(idx + 1) % REFRESH_OPTIONS.length];
      setRefreshRate(next, true);
    });

    $("sel-refresh").addEventListener("change", (e) => {
      setRefreshRate(Number(e.target.value), true);
    });

    document.addEventListener("visibilitychange", () => {
      if (!document.hidden && state.refreshSec > 0) {
        restartAutoRefresh(true);
      }
    });
  }

  // ==================== CUSTOM RANGE CALENDAR MODAL ====================
  function daysBetween(d1, d2) {
    const a = d1.split("-").map(Number);
    const b = d2.split("-").map(Number);
    const t1 = Date.UTC(a[0], a[1] - 1, a[2]);
    const t2 = Date.UTC(b[0], b[1] - 1, b[2]);
    return Math.round((t2 - t1) / 86400000);
  }

  function focusCalendarOn(ymd) {
    if (!ymd) return;
    const p = ymd.split("-").map(Number);
    state.calYear = p[0];
    state.calMonth = p[1] - 1;
  }

  function openRangeModal(fromDropdown) {
    const today = state.today || new Date().toISOString().slice(0, 10);
    const monthStart = today.slice(0, 8) + "01";
    state._rangeOpenedFromDropdown = !!fromDropdown;
    state.draftFrom = state.customFrom || monthStart;
    state.draftTo = state.customTo || today;
    state.draftStep = "start";
    focusCalendarOn(state.draftTo);
    renderRangeCalendar();
    $("range-modal").classList.remove("hidden");
  }

  function closeRangeModal(apply) {
    $("range-modal").classList.add("hidden");
    if (apply) {
      let f = state.draftFrom;
      let to = state.draftTo;
      if (f > to) { const tmp = f; f = to; to = tmp; }
      state.customFrom = f;
      state.customTo = to;
      state.period = "custom";
      state.prevPeriod = "custom";
      $("sel-period").value = "custom";
      loadSummary();
    } else if (state._rangeOpenedFromDropdown && state.period !== "custom") {
      $("sel-period").value = state.prevPeriod || state.period;
    }
  }

  function renderRangeCalendar() {
    const loc = state.lang === "ar" ? "ar-EG" : "en-US";
    const today = state.today || new Date().toISOString().slice(0, 10);
    const todayParts = today.split("-").map(Number);

    const fp = state.draftFrom.split("-").map(Number);
    const tp = state.draftTo.split("-").map(Number);
    $("rng-start-year").textContent = fp[0];
    $("rng-start-day").textContent = fmtShortDate(state.draftFrom);
    $("rng-end-year").textContent = tp[0];
    $("rng-end-day").textContent = fmtShortDate(state.draftTo);
    $("rng-start-tab").classList.toggle("active", state.draftStep === "start");
    $("rng-end-tab").classList.toggle("active", state.draftStep === "end");

    const mDate = new Date(state.calYear, state.calMonth, 1);
    $("cal-month-label").textContent = mDate.toLocaleDateString(loc, { month: "long", year: "numeric" });
    const atMaxMonth = (state.calYear > todayParts[0]) || (state.calYear === todayParts[0] && state.calMonth >= todayParts[1] - 1);
    $("cal-next").disabled = atMaxMonth;

    const wdays = state.lang === "ar"
      ? ["أح", "إث", "ثل", "أر", "خم", "جم", "سب"]
      : ["S", "M", "T", "W", "T", "F", "S"];
    $("cal-weekdays").innerHTML = wdays.map((w) => `<span>${w}</span>`).join("");

    const firstDow = new Date(Date.UTC(state.calYear, state.calMonth, 1)).getUTCDay();
    const cells = [];
    for (let i = 0; i < 42; i++) {
      const dayOffset = 1 - firstDow + i;
      const cellDate = new Date(Date.UTC(state.calYear, state.calMonth, dayOffset));
      const ymd = cellDate.toISOString().slice(0, 10);
      const dayNum = cellDate.getUTCDate();
      const inMonth = cellDate.getUTCMonth() === state.calMonth;
      const isFuture = ymd > today;
      const isEndpoint = (ymd === state.draftFrom || ymd === state.draftTo);
      const inRange = (ymd > state.draftFrom && ymd < state.draftTo);
      const isToday = ymd === today;

      const cls = ["cal-cell"];
      if (!inMonth) cls.push("other-month");
      if (isFuture) cls.push("disabled");
      if (isToday) cls.push("today");
      if (inRange) cls.push("in-range");
      if (isEndpoint) cls.push("endpoint");

      cells.push(`<button type="button" class="${cls.join(" ")}" data-ymd="${ymd}"${isFuture ? " disabled" : ""}>${dayNum}</button>`);
    }

    const grid = $("cal-grid");
    grid.innerHTML = cells.join("");
    grid.querySelectorAll(".cal-cell:not(:disabled)").forEach((btn) => {
      btn.addEventListener("click", () => {
        const picked = btn.dataset.ymd;
        if (state.draftStep === "start") {
          state.draftFrom = picked;
          if (picked > state.draftTo) state.draftTo = picked;
          state.draftStep = "end";
        } else {
          if (picked < state.draftFrom) {
            state.draftTo = state.draftFrom;
            state.draftFrom = picked;
          } else {
            state.draftTo = picked;
          }
          state.draftStep = "start";
        }
        renderRangeCalendar();
      });
    });
  }

  function updateRefreshUI() {
    const pill = $("btn-refresh-rate");
    const sel = $("sel-refresh");
    const dot = $("hdr-pulse");
    const s = state.refreshSec;
    if (pill) {
      pill.textContent = s > 0 ? `↻ ${s}s` : (state.lang === "ar" ? "⏸ متوقف" : "⏸ Off");
      pill.classList.toggle("fast", s > 0 && s <= 3);
      pill.classList.toggle("paused", s === 0);
    }
    if (sel) sel.value = String(s);
    if (dot) dot.classList.toggle("paused", s === 0);
  }

  function setRefreshRate(sec, notify) {
    state.refreshSec = REFRESH_OPTIONS.includes(sec) ? sec : 3;
    localStorage.setItem("ng_refresh_sec", String(state.refreshSec));
    updateRefreshUI();
    if (notify) {
      const msg = state.refreshSec > 0
        ? t("ref_toast_on").replace("{s}", state.refreshSec)
        : t("ref_toast_off");
      showToast(msg);
    }
    restartAutoRefresh(false);
  }

  async function runRefreshTick() {
    if (state.refreshSec <= 0) return;
    if (!document.hidden) {
      const tasks = [loadLive()];
      const summaryIntervalMs = Math.max(3, state.refreshSec) * 1000;
      if ((state.tab === "usage" || state.tab === "networks")
          && (Date.now() - state.lastSummaryTs >= summaryIntervalMs - 150)) {
        tasks.push(loadSummary());
      }
      if ((state.tab === "networks" || state.tab === "live")
          && (Date.now() - state.lastPingTs >= 12000)) {
        tasks.push(loadWanPing(false));
      }
      await Promise.all(tasks);
    }
    if (state.refreshSec > 0) {
      state.loopTimer = setTimeout(runRefreshTick, state.refreshSec * 1000);
    }
  }

  function restartAutoRefresh(immediate) {
    if (state.loopTimer) {
      clearTimeout(state.loopTimer);
      state.loopTimer = null;
    }
    if (state.refreshSec <= 0) return;
    state.loopTimer = setTimeout(runRefreshTick, immediate ? 50 : state.refreshSec * 1000);
  }

  // ==================== INIT ====================
  applyTheme(state.theme);
  applyLang();
  bindEvents();
  Promise.all([loadSummary(), loadLive(), loadWanPing(false)]).finally(() => {
    restartAutoRefresh(false);
  });
})();
