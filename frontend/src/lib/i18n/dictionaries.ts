import type {
  BossQuestDifficulty,
  CharacterRankCode,
  NodeStatus,
  SkillCategory,
} from "@/lib/gitupskill-types";
import type { Locale } from "./types";

export interface Dictionary {
  meta: {
    siteTitle: string;
    siteDescription: string;
    userPageTitle: (username: string) => string;
    userPageDescription: (username: string) => string;
    userCardAlt: (username: string) => string;
  };
  header: {
    skipToContent: string;
    navLabel: string;
    leaderboard: string;
    compare: string;
    connectGithub: string;
    returnToProfile: (username: string) => string;
    openCard: string;
    lvlShort: string;
    languageLabel: string;
    starCta: string;
    starOnGithubAria: string;
  };
  hero: {
    heading: string;
    subtitleBefore: string;
    subtitleAnd: string;
    subtitleAfter: string;
    usernameLabel: string;
    usernamePlaceholder: string;
    scan: string;
    scanning: string;
    scanSteps: [string, string, string, string];
    invalidUsername: string;
    unexpectedError: string;
    retryAfter: (seconds: number) => string;
    scanningStatus: (username: string) => string;
    scannedStatus: (username: string, unlocked: number, level: number, rankTitle: string) => string;
    returnedStatus: (username: string) => string;
    inspectedStatus: (username: string) => string;
    comparingStatus: (left: string, right: string) => string;
  };
  welcome: {
    title: string;
    description: string;
    scanCta: string;
    leaderboardCta: string;
    liveProfilesLabel: string;
    features: {
      treeTitle: string;
      treeDesc: string;
      questsTitle: string;
      questsDesc: string;
      cardTitle: string;
      cardDesc: string;
    };
  };
  validation: {
    usernameRequired: string;
    usernameFormat: string;
  };
  scanDelta: {
    sinceLastScan: (username: string) => string;
    xpUnchanged: string;
    newlyUnlocked: string;
    noChanges: string;
    closeAria: string;
  };
  tabs: {
    viewsAria: string;
    skillTree: string;
    bossQuests: string;
    showCard: string;
  };
  activity: {
    heading: string;
    countLabel: (count: number) => string;
    empty: string;
  };
  categories: Record<SkillCategory, string>;
  statuses: Record<NodeStatus, string>;
  difficulties: Record<BossQuestDifficulty, string>;
  ranks: Record<CharacterRankCode, { stageLabel: string }>;
  skillTree: {
    levelProgressAria: string;
    levelLabel: (level: number) => string;
    nextLevelXp: (xp: string) => string;
    maxRankReached: string;
    totalXp: (xp: string) => string;
    legendAria: string;
    mapAria: string;
    tierLabel: (tier: number) => string;
    inspectorTitle: string;
    closeInspectorAria: string;
    emptyInspectorTitle: string;
    emptyInspectorBody: string;
    xpLabel: string;
    masteryLabel: string;
    prerequisitesLabel: string;
    noneLabel: string;
    evidencesTitle: (count: number) => string;
    noEvidences: string;
    bossQuestCta: string;
    unlockedCountLabel: (unlocked: number, total: number) => string;
    statusUnlockedHint: string;
    statusAvailableHint: string;
    statusLockedHint: string;
  };
  bossQuests: {
    heading: string;
    subtitle: string;
    countBadge: (count: number) => string;
    emptyTitle: string;
    emptyBody: string;
    prereqReady: string;
    prereqLocked: string;
    deliverableLabel: string;
    acceptanceLabel: string;
    inspectInTree: string;
    showMore: (remaining: number) => string;
    showLess: string;
    completedToggle: (count: number) => string;
    completedBadge: string;
    completedReposCount: (count: number) => string;
  };
  card: {
    title: string;
    subtitle: string;
    downloadPng: string;
    downloadingPng: string;
    downloadSvg: string;
    openFullView: string;
    closeFullView: string;
    skillsChip: string;
    levelChip: (level: number) => string;
    xpProgressLabel: string;
    nextLevelLabel: (xp: string) => string;
    maxTierLabel: string;
    verifiedSkillsLabel: string;
    moreSkillsCount: (count: number) => string;
    noSkillsYet: string;
    exportError: string;
  };
  titlePicker: {
    heading: string;
    unlockedCount: (unlocked: number, total: number) => string;
    groupAria: string;
    noTitle: string;
    showLess: string;
    showAll: (hidden: number) => string;
    hideLocked: string;
    showLocked: (count: number) => string;
    lockedHeading: string;
  };
  shareHub: {
    heading: string;
    profileLinkLabel: string;
    copyLink: string;
    copied: string;
    shareWhatsapp: string;
    shareLinkedin: string;
    readmeToggle: string;
    formatLabel: string;
    copyEmbed: string;
    localOriginNotice: string;
    copiedLinkAnnouncement: string;
    copiedEmbedAnnouncement: string;
    copyFailedAnnouncement: string;
    shareMessage: (username: string, profileUrl: string) => string;
  };
  leaderboard: {
    heading: string;
    subtitle: string;
    refreshAria: string;
    searchPlaceholder: string;
    clearSearchAria: string;
    filterGroupAria: string;
    allRanks: string;
    loadingLabel: string;
    errorTitle: string;
    retry: string;
    emptyTitle: string;
    emptyBody: string;
    scanPromptBtn: string;
    podiumTitle: string;
    tableHeaders: {
      rank: string;
      developer: string;
      tier: string;
      level: string;
      xp: string;
      skills: string;
      depth: string;
      actions: string;
    };
    youBadge: string;
    inspectSkills: string;
    inspectCard: string;
    paginationInfo: (page: number, totalPages: number, totalCount: string) => string;
    prevPage: string;
    nextPage: string;
  };
  compare: {
    heading: string;
    subtitle: string;
    leftLabel: string;
    rightLabel: string;
    searchPlaceholder: string;
    scanAndCompare: string;
    clearOpponent: string;
    loadingAria: string;
    noLeftTitle: string;
    noLeftBody: string;
    scanLeftBtn: string;
    emptyTitle: string;
    emptyBody: string;
    winnerBadge: string;
    tieBadge: string;
    xpDiffLabel: (diff: string, leader: string) => string;
    levelDiffLabel: (diff: number) => string;
    unlockedDiffLabel: (diff: number) => string;
    categoryBreakdownTitle: string;
    xpSourceBreakdownTitle: string;
    breadthXpLabel: string;
    depthXpLabel: string;
    impactXpLabel: string;
    breadthAxisLabel: string;
    depthAxisLabel: string;
    reposSummary: (publicCount: number, deepScannedCount: number) => string;
    sharedSkillsTitle: (count: number) => string;
    onlyLeftTitle: (username: string, count: number) => string;
    onlyRightTitle: (username: string, count: number) => string;
    noSharedSkills: string;
    noUniqueSkills: string;
    analysisSteps: readonly [string, string, string];
    scanErrorFallback: string;
  };
  drawer: {
    closeAria: string;
    cardView: string;
    skillsView: string;
    compareWithSelf: string;
    viewOnGithub: string;
    reposScanned: (count: number) => string;
    unlockedSummary: (unlocked: number, total: number, pct: number) => string;
    noUnlockedSkills: string;
    xpUnit: string;
  };
}

const TR_DICT: Dictionary = {
  meta: {
    siteTitle: "GitUpskill — GitHub Yetenek Ağacı ve Geliştirici Kartı",
    siteDescription:
      "GitHub repolarından otomatik bağlı Skill Tree haritası, Boss Quest görevleri ve 6 aşamalı çerçeve evrimi geliştirici kartı üretin.",
    userPageTitle: (username) =>
      `@${username} — GitUpskill Geliştirici Kartı & Yetenek Ağacı`,
    userPageDescription: (username) =>
      `GitUpskill üzerinde @${username} geliştiricisinin GitHub yetenek ağacını ve geliştirici kartını incele.`,
    userCardAlt: (username) => `@${username} GitUpskill Geliştirici Kartı`,
  },
  header: {
    skipToContent: "İçeriğe atla",
    navLabel: "Ana navigasyon",
    leaderboard: "Sıralama",
    compare: "Karşılaştır",
    connectGithub: "GitHub Bağla",
    returnToProfile: (username) => `Kendi profiline dön (@${username})`,
    openCard: "Kartını aç",
    lvlShort: "Lvl",
    languageLabel: "Dil seçimi",
    starCta: "Yıldız Ver",
    starOnGithubAria: "GitUpskill GitHub deposuna yıldız ver (yeni sekmede açılır)",
  },
  hero: {
    heading: "GitHub repolarından canlı yetenek ağacı.",
    subtitleBefore: "Kullanıcı adını yaz;",
    subtitleAnd: "ve",
    subtitleAfter:
      "gibi proje dosyalarından Yetenek Ağacı haritan ve eksik dallar için Boss Görevlerin çıksın.",
    usernameLabel: "GitHub Kullanıcı Adı",
    usernamePlaceholder: "github kullanıcı adı (giriş gerekmez)",
    scan: "Tara",
    scanning: "Taranıyor",
    scanSteps: [
      "GitHub profili ve açık depolar getiriliyor...",
      "Bağımlılık ve teknoloji dosyaları taranıyor...",
      "Yetenek ağacı, XP ve rütbe hesaplanıyor...",
      "Boss görevleri ve geliştirici kartı hazırlanıyor...",
    ],
    invalidUsername: "Geçersiz GitHub kullanıcı adı.",
    unexpectedError: "Tarama sırasında beklenmeyen bir hata oluştu.",
    retryAfter: (seconds) => ` (${seconds} sn sonra tekrar deneyin)`,
    scanningStatus: (username) => `${username} depoları taranıyor...`,
    scannedStatus: (username, unlocked, level, rankTitle) =>
      `${username} tarandı: ${unlocked} düğüm açık, Seviye ${level} ${rankTitle}.`,
    returnedStatus: (username) => `Kendi profilinize dönüldü: @${username}.`,
    inspectedStatus: (username) =>
      `@${username} profili inceleme panelinde açıldı.`,
    comparingStatus: (left, right) =>
      `@${left} ile @${right} karşılaştırılıyor.`,
  },
  welcome: {
    title: "GitHub profilini tara, mühendislik haritanı çıkar.",
    description:
      "Yukarıya bir GitHub kullanıcı adı yazarak açık depolarındaki teknoloji yığınını analiz et, Yetenek Ağacını aç ve Geliştirici Kartını oluştur.",
    scanCta: "Kullanıcı Adı Ara",
    leaderboardCta: "Sıralamayı İncele",
    liveProfilesLabel: "Son taranan geliştiriciler:",
    features: {
      treeTitle: "24 Düğümlü Yetenek Ağacı",
      treeDesc: "Backend, Frontend, Veri, Konteyner ve Bulut katmanlarında gerçek kod kanıtlarıyla XP kazan.",
      questsTitle: "Akıllı Boss Görevleri",
      questsDesc: "Eksik veya kilitli dallar için seviyene uygun somut proje görevleri al.",
      cardTitle: "Paylaşılabilir Geliştirici Kartı",
      cardDesc: "Dinamik PNG/SVG kartını indir veya GitHub README profiline göm.",
    },
  },
  validation: {
    usernameRequired: "GitHub kullanıcı adı gerekli.",
    usernameFormat:
      "1-39 karakter uzunluğunda alfanümerik karakterler veya tek tire kullanın (başta, sonda veya ardışık tire olamaz).",
  },
  scanDelta: {
    sinceLastScan: (username) => `Son Taramadan Beri (@${username})`,
    xpUnchanged: "XP Değişmedi",
    newlyUnlocked: "Yeni açılanlar:",
    noChanges:
      "Son taramadan bu yana yeni yetkinlik veya XP değişimi tespit edilmedi.",
    closeAria: "Gelişim özetini kapat",
  },
  tabs: {
    viewsAria: "GitUpskill görünümleri",
    skillTree: "Yetenek Ağacı",
    bossQuests: "Boss Görevleri",
    showCard: "Kartını Göster",
  },
  activity: {
    heading: "Son Aktiviteler",
    countLabel: (count) => `${count} kayıt`,
    empty: "Bu profil için henüz kaydedilmiş olay yok.",
  },
  categories: {
    BACKEND: "Backend & API",
    FRONTEND: "Frontend & Mobile",
    DATA_MESSAGING: "Veri & Mesajlaşma",
    CONTAINERS_ORCHESTRATION: "Konteyner & Orkestrasyon",
    CLOUD_IAC: "Bulut & IaC",
    CICD_QUALITY: "CI/CD & Test",
  },
  statuses: {
    UNLOCKED: "Açık",
    AVAILABLE: "Hazır",
    LOCKED: "Kilitli",
  },
  difficulties: {
    NORMAL: "Normal",
    EPIC: "Destansı",
    LEGENDARY: "Efsanevi",
  },
  ranks: {
    BRONZE: { stageLabel: "Aşama 1/6 · Bronze (Seviye 1–2)" },
    SILVER: { stageLabel: "Aşama 2/6 · Silver (Seviye 3–4)" },
    GOLD: { stageLabel: "Aşama 3/6 · Gold (Seviye 5–6)" },
    PLATINUM: { stageLabel: "Aşama 4/6 · Platinum (Seviye 7–8)" },
    DIAMOND: { stageLabel: "Aşama 5/6 · Diamond (Seviye 9–10)" },
    GRAND_ARCHITECT: { stageLabel: "Aşama 6/6 · Grand Architect (Seviye 11+)" },
  },
  skillTree: {
    levelProgressAria: "Seviye ve rütbe ilerlemesi",
    levelLabel: (level) => `Seviye ${level}`,
    nextLevelXp: (xp) => `Sonraki seviye için ${xp} XP`,
    maxRankReached: "Maksimum rütbe aşamasına ulaşıldı",
    totalXp: (xp) => `${xp} XP`,
    legendAria: "Düğüm durum açıklamaları",
    mapAria: "Etkileşimli Yetenek Ağacı Haritası",
    tierLabel: (tier) => `Katman ${tier}`,
    inspectorTitle: "Düğüm Detayı",
    closeInspectorAria: "Detay panelini kapat",
    emptyInspectorTitle: "Bir yetkinlik düğümü seçin",
    emptyInspectorBody:
      "Kanıt dosyalarını, XP ilerlemesini ve önkoşul dallarını görmek için haritadan bir düğüme tıklayın.",
    xpLabel: "Kazanılan XP",
    masteryLabel: "Ustalık",
    prerequisitesLabel: "Önkoşullar",
    noneLabel: "Yok (Kök düğüm)",
    evidencesTitle: (count) => `Doğrulanmış Kanıtlar (${count})`,
    noEvidences:
      "Bu yetkinlik için henüz depo kanıtı bulunamadı. İlgili dosyaları ekleyerek XP kazanabilirsiniz.",
    bossQuestCta: "Bu dal için Boss Quest görevini incele",
    unlockedCountLabel: (unlocked, total) => `${unlocked}/${total} Açık`,
    statusUnlockedHint: "Depo dosyalarıyla doğrulandı",
    statusAvailableHint: "Önkoşullar tamam, açılmaya hazır",
    statusLockedHint: "Önkoşul yetkinlikler bekleniyor",
  },
  bossQuests: {
    heading: "Boss Quest Görevleri",
    subtitle:
      "Eksik yetkinlik dallarını açmak için gerçek depo dosyaları üretin ve tekrar tarayın.",
    countBadge: (count) => `${count} Aktif Görev`,
    emptyTitle: "Tüm Boss Quest görevleri tamamlandı!",
    emptyBody:
      "Tebrikler — yetenek ağacındaki tüm hedefler doğrulanmış durumda.",
    prereqReady: "Önkoşullar Hazır",
    prereqLocked: "Önkoşul Bekleniyor",
    deliverableLabel: "Teslimat Dosyası",
    acceptanceLabel: "Kabul Kriterleri",
    inspectInTree: "Ağaçta Gör",
    showMore: (remaining) => `Tümünü Göster (+${remaining} Görev)`,
    showLess: "Daha Az Göster",
    completedToggle: (count) => `Tamamlanan Görevler (${count})`,
    completedBadge: "Tamamlandı",
    completedReposCount: (count) => `${count} repoda doğrulandı`,
  },
  card: {
    title: "Geliştirici Kartı",
    subtitle: "6 aşamalı donanım kartı evrimi — gerçek zamanlı XP ve rozetler.",
    downloadPng: "PNG İndir",
    downloadingPng: "Hazırlanıyor...",
    downloadSvg: "SVG İndir",
    openFullView: "Tam Ekran",
    closeFullView: "Kapat",
    skillsChip: "YETKİNLİK",
    levelChip: (level) => `LVL ${level}`,
    xpProgressLabel: "XP İlerlemesi",
    nextLevelLabel: (xp) => `Sonraki: ${xp} XP`,
    maxTierLabel: "MAX RÜTBE",
    verifiedSkillsLabel: "Doğrulanmış Yetkinlikler",
    moreSkillsCount: (count) => `+${count} daha`,
    noSkillsYet: "Henüz doğrulanmış yetkinlik yok",
    exportError: "Kart indirilirken bir sorun oluştu.",
  },
  titlePicker: {
    heading: "Kart Ünvanı (Title)",
    unlockedCount: (unlocked, total) => `${unlocked}/${total} Açık`,
    groupAria: "Kart ünvanı seçenekleri",
    noTitle: "Ünvansız",
    showLess: "Daha az göster",
    showAll: (hidden) => `Tüm ünvanları göster (+${hidden})`,
    hideLocked: "Kilitli ünvanları gizle",
    showLocked: (count) => `Kilitli ünvanlar (${count})`,
    lockedHeading: "Kilitli Ünvanlar",
  },
  shareHub: {
    heading: "Paylaş",
    profileLinkLabel: "Profil Bağlantısı",
    copyLink: "Bağlantıyı Kopyala",
    copied: "Kopyalandı!",
    shareWhatsapp: "WhatsApp",
    shareLinkedin: "LinkedIn",
    readmeToggle: "GitHub README Yerleştirme Kodu",
    formatLabel: "Format",
    copyEmbed: "Kodu Kopyala",
    localOriginNotice:
      "Yerel geliştirme ortamındasınız. GitHub README içinde görselin yüklenmesi için canlı (public) URL gereklidir.",
    copiedLinkAnnouncement: "Profil bağlantısı panoya kopyalandı.",
    copiedEmbedAnnouncement: "README yerleştirme kodu panoya kopyalandı.",
    copyFailedAnnouncement:
      "Kopyalama başarısız oldu; metni manuel seçip kopyalayabilirsiniz.",
    shareMessage: (username, profileUrl) =>
      `@${username} GitUpskill geliştirici kartıma ve yetenek ağacıma göz at!\n${profileUrl}`,
  },
  leaderboard: {
    heading: "Geliştirici Sıralaması",
    subtitle: "Doğrulanmış GitHub taramalarına göre en yüksek XP ve yetkinlik skorları.",
    refreshAria: "Sıralamayı yenile",
    searchPlaceholder: "Kullanıcı adı ara...",
    clearSearchAria: "Aramayı temizle",
    filterGroupAria: "Rütbe filtresi",
    allRanks: "Tümü",
    loadingLabel: "Sıralama yükleniyor...",
    errorTitle: "Sıralama alınamadı",
    retry: "Tekrar Dene",
    emptyTitle: "Eşleşen geliştirici bulunamadı",
    emptyBody: "Arama filtresini değiştirin veya yeni bir GitHub profili tarayın.",
    scanPromptBtn: "Profil Tara",
    podiumTitle: "İlk 3 Lider",
    tableHeaders: {
      rank: "#",
      developer: "Geliştirici",
      tier: "Rütbe",
      level: "Seviye",
      xp: "Toplam XP",
      skills: "Yetkinlik",
      depth: "Derinlik",
      actions: "İncele",
    },
    youBadge: "Sen",
    inspectSkills: "Ağaç",
    inspectCard: "Kart",
    paginationInfo: (page, totalPages, totalCount) =>
      `Sayfa ${page} / ${totalPages} · Toplam ${totalCount} geliştirici`,
    prevPage: "Önceki",
    nextPage: "Sonraki",
  },
  compare: {
    heading: "Geliştirici Karşılaştırma",
    subtitle: "İki GitHub profilinin yetenek ağaçlarını, kategori derinliğini ve XP farklarını yan yana kıyaslayın.",
    leftLabel: "Sol Profil (Sen)",
    rightLabel: "Karşılaştırılacak Profil",
    searchPlaceholder: "GitHub kullanıcı adı yazın (örn. torvalds)",
    scanAndCompare: "Tara & Kıyasla",
    clearOpponent: "Temizle",
    loadingAria: "Karşılaştırma yükleniyor",
    noLeftTitle: "Karşılaştırma için önce bir profil tarayın",
    noLeftBody:
      "Sol tarafta kıyaslanacak ana profili belirlemek için yukarıdaki arama çubuğundan bir GitHub kullanıcı adı tarayın.",
    scanLeftBtn: "Profil Tara",
    emptyTitle: "Karşılaştırmak için ikinci bir geliştirici seçin",
    emptyBody:
      "Yukarıya bir GitHub kullanıcı adı yazıp tarayın ve yetenekleri yan yana kıyaslayın.",
    winnerBadge: "Önde",
    tieBadge: "Eşit",
    xpDiffLabel: (diff, leader) => `${leader} +${diff} XP önde`,
    levelDiffLabel: (diff) => `+${diff} Seviye`,
    unlockedDiffLabel: (diff) => `+${diff} Yetkinlik`,
    categoryBreakdownTitle: "Kategori Bazlı Yetkinlik Genişliği",
    xpSourceBreakdownTitle: "XP Kaynak Dağılımı",
    breadthXpLabel: "Teknoloji Genişliği XP",
    depthXpLabel: "Mühendislik Derinliği XP",
    impactXpLabel: "Açık Kaynak Etkisi XP",
    breadthAxisLabel: "Yetkinlik",
    depthAxisLabel: "Derinlik",
    reposSummary: (publicCount, deepScannedCount) =>
      publicCount > deepScannedCount
        ? `${publicCount} repo analiz edildi · En etkili ${deepScannedCount} repo derin tarandı`
        : `${deepScannedCount} / ${deepScannedCount} repo derin tarandı`,
    sharedSkillsTitle: (count) => `Ortak Yetkinlikler (${count})`,
    onlyLeftTitle: (username, count) => `Sadece @${username} (${count})`,
    onlyRightTitle: (username, count) => `Sadece @${username} (${count})`,
    noSharedSkills: "Ortak açık yetkinlik bulunamadı.",
    noUniqueSkills: "Benzersiz yetkinlik yok.",
    analysisSteps: [
      "Yetenek ağaçları & dallar taranıyor...",
      "Kategori derinliği & XP ağırlıkları hesaplanıyor...",
      "Kazanan profil belirleniyor...",
    ],
    scanErrorFallback: "Karşılaştırma profili taranırken bir hata oluştu.",
  },
  drawer: {
    closeAria: "İnceleme panelini kapat",
    cardView: "Kart",
    skillsView: "Yetenekler",
    compareWithSelf: "Kendimle Kıyasla",
    viewOnGithub: "GitHub",
    reposScanned: (count) => `${count} depo tarandı`,
    unlockedSummary: (unlocked, total, pct) =>
      `${unlocked}/${total} Yetkinlik Açık (%${pct})`,
    noUnlockedSkills: "Henüz açık yetkinlik bulunmuyor.",
    xpUnit: "XP",
  },
};

const EN_DICT: Dictionary = {
  meta: {
    siteTitle: "GitUpskill — GitHub Skill Tree & Developer Card",
    siteDescription:
      "Generate an auto-linked Skill Tree, Boss Quests, and a 6-tier evolving developer card directly from GitHub repositories.",
    userPageTitle: (username) =>
      `@${username} — GitUpskill Developer Card & Skill Tree`,
    userPageDescription: (username) =>
      `Explore @${username}'s GitHub skill tree and developer card on GitUpskill.`,
    userCardAlt: (username) => `@${username} GitUpskill Developer Card`,
  },
  header: {
    skipToContent: "Skip to content",
    navLabel: "Main navigation",
    leaderboard: "Leaderboard",
    compare: "Compare",
    connectGithub: "Connect GitHub",
    returnToProfile: (username) => `Return to your profile (@${username})`,
    openCard: "Open your card",
    lvlShort: "Lvl",
    languageLabel: "Language selection",
    starCta: "Star",
    starOnGithubAria: "Star GitUpskill on GitHub (opens in a new tab)",
  },
  hero: {
    heading: "Live skill tree from GitHub repositories.",
    subtitleBefore: "Enter a username to generate your Skill Tree and Boss Quests from",
    subtitleAnd: "and",
    subtitleAfter: "and similar project files across your repositories.",
    usernameLabel: "GitHub Username",
    usernamePlaceholder: "github username (no login required)",
    scan: "Scan",
    scanning: "Scanning",
    scanSteps: [
      "Fetching GitHub profile and public repositories...",
      "Scanning dependency and manifest files...",
      "Calculating skill tree, XP, and character rank...",
      "Preparing boss quests and developer card...",
    ],
    invalidUsername: "Invalid GitHub username.",
    unexpectedError: "An unexpected error occurred during scanning.",
    retryAfter: (seconds) => ` (retry in ${seconds}s)`,
    scanningStatus: (username) => `Scanning ${username} repositories...`,
    scannedStatus: (username, unlocked, level, rankTitle) =>
      `Scanned ${username}: ${unlocked} nodes unlocked, Level ${level} ${rankTitle}.`,
    returnedStatus: (username) => `Returned to your profile: @${username}.`,
    inspectedStatus: (username) =>
      `Opened @${username} profile in the inspector drawer.`,
    comparingStatus: (left, right) =>
      `Comparing @${left} with @${right}.`,
  },
  welcome: {
    title: "Scan your GitHub profile, map your engineering stack.",
    description:
      "Enter any GitHub username above to inspect public repositories, unlock your 24-node Skill Tree, and generate your Developer Card.",
    scanCta: "Search Username",
    leaderboardCta: "Explore Leaderboard",
    liveProfilesLabel: "Recently scanned developers:",
    features: {
      treeTitle: "24-Node Skill Tree",
      treeDesc: "Earn XP across Backend, Frontend, Data, Containers, and Cloud from real repository artifacts.",
      questsTitle: "Smart Boss Quests",
      questsDesc: "Get actionable project quests tailored to your unlocked stack and missing branches.",
      cardTitle: "Shareable Developer Card",
      cardDesc: "Download your dynamic PNG/SVG card or embed it directly in your GitHub README.",
    },
  },
  validation: {
    usernameRequired: "GitHub username is required.",
    usernameFormat:
      "Use 1-39 alphanumeric characters or single hyphens (no leading, trailing, or consecutive hyphens).",
  },
  scanDelta: {
    sinceLastScan: (username) => `Since Last Scan (@${username})`,
    xpUnchanged: "XP Unchanged",
    newlyUnlocked: "Newly unlocked:",
    noChanges:
      "No new skills or XP changes detected since the previous scan.",
    closeAria: "Dismiss scan summary",
  },
  tabs: {
    viewsAria: "GitUpskill views",
    skillTree: "Skill Tree",
    bossQuests: "Boss Quests",
    showCard: "Show Card",
  },
  activity: {
    heading: "Recent Activity",
    countLabel: (count) => `${count} ${count === 1 ? "event" : "events"}`,
    empty: "No recorded events for this profile yet.",
  },
  categories: {
    BACKEND: "Backend & API",
    FRONTEND: "Frontend & Mobile",
    DATA_MESSAGING: "Data & Messaging",
    CONTAINERS_ORCHESTRATION: "Containers & Orchestration",
    CLOUD_IAC: "Cloud & IaC",
    CICD_QUALITY: "CI/CD & Quality",
  },
  statuses: {
    UNLOCKED: "Unlocked",
    AVAILABLE: "Available",
    LOCKED: "Locked",
  },
  difficulties: {
    NORMAL: "Normal",
    EPIC: "Destansı",
    LEGENDARY: "Efsanevi",
  },
  ranks: {
    BRONZE: { stageLabel: "Tier 1/6 · Bronze (Level 1–2)" },
    SILVER: { stageLabel: "Tier 2/6 · Silver (Level 3–4)" },
    GOLD: { stageLabel: "Tier 3/6 · Gold (Level 5–6)" },
    PLATINUM: { stageLabel: "Tier 4/6 · Platinum (Level 7–8)" },
    DIAMOND: { stageLabel: "Tier 5/6 · Diamond (Level 9–10)" },
    GRAND_ARCHITECT: { stageLabel: "Tier 6/6 · Grand Architect (Level 11+)" },
  },
  skillTree: {
    levelProgressAria: "Level and rank progress",
    levelLabel: (level) => `Level ${level}`,
    nextLevelXp: (xp) => `${xp} XP to next level`,
    maxRankReached: "Maximum rank tier reached",
    totalXp: (xp) => `${xp} XP`,
    legendAria: "Node status legend",
    mapAria: "Interactive Skill Tree Map",
    tierLabel: (tier) => `Tier ${tier}`,
    inspectorTitle: "Node Details",
    closeInspectorAria: "Close details panel",
    emptyInspectorTitle: "Select a skill node",
    emptyInspectorBody:
      "Click any node on the map to inspect verified repository evidence, XP progress, and prerequisite branches.",
    xpLabel: "Earned XP",
    masteryLabel: "Mastery",
    prerequisitesLabel: "Prerequisites",
    noneLabel: "None (Root node)",
    evidencesTitle: (count) => `Verified Evidence (${count})`,
    noEvidences:
      "No repository evidence found for this skill yet. Add matching artifacts to earn XP.",
    bossQuestCta: "Inspect Boss Quest for this branch",
    unlockedCountLabel: (unlocked, total) => `${unlocked}/${total} Unlocked`,
    statusUnlockedHint: "Verified from repository files",
    statusAvailableHint: "Prerequisites met, ready to unlock",
    statusLockedHint: "Waiting on prerequisite skills",
  },
  bossQuests: {
    heading: "Boss Quests",
    subtitle:
      "Ship real repository artifacts to unlock missing skill branches, then re-scan.",
    countBadge: (count) => `${count} Active ${count === 1 ? "Quest" : "Quests"}`,
    emptyTitle: "All Boss Quests completed!",
    emptyBody:
      "Congratulations — every target skill in the tree is verified.",
    prereqReady: "Prerequisites Ready",
    prereqLocked: "Prerequisites Locked",
    deliverableLabel: "Deliverable Artifact",
    acceptanceLabel: "Acceptance Criteria",
    inspectInTree: "View in Tree",
    showMore: (remaining) => `Show All (+${remaining} Quests)`,
    showLess: "Show Less",
    completedToggle: (count) => `Completed Quests (${count})`,
    completedBadge: "Completed",
    completedReposCount: (count) => `Verified in ${count} ${count === 1 ? "repo" : "repos"}`,
  },
  card: {
    title: "Developer Card",
    subtitle: "6-tier hardware card evolution — real-time XP and badges.",
    downloadPng: "Download PNG",
    downloadingPng: "Preparing...",
    downloadSvg: "Download SVG",
    openFullView: "Full View",
    closeFullView: "Close",
    skillsChip: "SKILLS",
    levelChip: (level) => `LVL ${level}`,
    xpProgressLabel: "XP Progress",
    nextLevelLabel: (xp) => `Next: ${xp} XP`,
    maxTierLabel: "MAX TIER",
    verifiedSkillsLabel: "Verified Skills",
    moreSkillsCount: (count) => `+${count} more`,
    noSkillsYet: "No verified skills yet",
    exportError: "Failed to export card image.",
  },
  titlePicker: {
    heading: "Card Title",
    unlockedCount: (unlocked, total) => `${unlocked}/${total} Unlocked`,
    groupAria: "Card title options",
    noTitle: "No Title",
    showLess: "Show less",
    showAll: (hidden) => `Show all titles (+${hidden})`,
    hideLocked: "Hide locked titles",
    showLocked: (count) => `Locked titles (${count})`,
    lockedHeading: "Locked Titles",
  },
  shareHub: {
    heading: "Share",
    profileLinkLabel: "Profile Link",
    copyLink: "Copy Link",
    copied: "Copied!",
    shareWhatsapp: "WhatsApp",
    shareLinkedin: "LinkedIn",
    readmeToggle: "GitHub README Embed Code",
    formatLabel: "Format",
    copyEmbed: "Copy Code",
    localOriginNotice:
      "You are in a local dev environment. A public URL is required for the card image to render inside a GitHub README.",
    copiedLinkAnnouncement: "Profile link copied to clipboard.",
    copiedEmbedAnnouncement: "README embed snippet copied to clipboard.",
    copyFailedAnnouncement:
      "Copy failed; please select and copy the text manually.",
    shareMessage: (username, profileUrl) =>
      `Check out my @${username} GitUpskill developer card and skill tree!\n${profileUrl}`,
  },
  leaderboard: {
    heading: "Developer Leaderboard",
    subtitle: "Top XP and skill scores across verified GitHub scans.",
    refreshAria: "Refresh leaderboard",
    searchPlaceholder: "Search username...",
    clearSearchAria: "Clear search",
    filterGroupAria: "Filter by rank",
    allRanks: "All",
    loadingLabel: "Loading leaderboard...",
    errorTitle: "Failed to load leaderboard",
    retry: "Retry",
    emptyTitle: "No matching developers found",
    emptyBody: "Adjust your search filter or scan a new GitHub profile.",
    scanPromptBtn: "Scan Profile",
    podiumTitle: "Top 3 Leaders",
    tableHeaders: {
      rank: "#",
      developer: "Developer",
      tier: "Tier",
      level: "Level",
      xp: "Total XP",
      skills: "Skills",
      depth: "Depth",
      actions: "Inspect",
    },
    youBadge: "You",
    inspectSkills: "Tree",
    inspectCard: "Card",
    paginationInfo: (page, totalPages, totalCount) =>
      `Page ${page} / ${totalPages} · ${totalCount} developers total`,
    prevPage: "Previous",
    nextPage: "Next",
  },
  compare: {
    heading: "Developer Comparison",
    subtitle: "Compare skill trees, category depth, and XP differentials side by side.",
    leftLabel: "Left Profile (You)",
    rightLabel: "Opponent Profile",
    searchPlaceholder: "Enter GitHub username (e.g. torvalds)",
    scanAndCompare: "Scan & Compare",
    clearOpponent: "Clear",
    loadingAria: "Loading comparison",
    noLeftTitle: "Scan a profile first to compare",
    noLeftBody:
      "Enter a GitHub username in the top search bar to set the baseline profile for side-by-side comparison.",
    scanLeftBtn: "Scan Profile",
    emptyTitle: "Select a second developer to compare",
    emptyBody:
      "Enter a GitHub username above to scan and compare skills side by side.",
    winnerBadge: "Ahead",
    tieBadge: "Tied",
    xpDiffLabel: (diff, leader) => `${leader} ahead by +${diff} XP`,
    levelDiffLabel: (diff) => `+${diff} Level`,
    unlockedDiffLabel: (diff) => `+${diff} Skills`,
    categoryBreakdownTitle: "Category Competence Breadth",
    xpSourceBreakdownTitle: "XP Source Breakdown",
    breadthXpLabel: "Tech Breadth XP",
    depthXpLabel: "Engineering Depth XP",
    impactXpLabel: "Open-Source Impact XP",
    breadthAxisLabel: "Breadth",
    depthAxisLabel: "Depth",
    reposSummary: (publicCount, deepScannedCount) =>
      publicCount > deepScannedCount
        ? `${publicCount} repos analyzed · Top ${deepScannedCount} deep scanned`
        : `${deepScannedCount} / ${deepScannedCount} ${deepScannedCount === 1 ? "repo" : "repos"} deep scanned`,
    sharedSkillsTitle: (count) => `Shared Skills (${count})`,
    onlyLeftTitle: (username, count) => `Only @${username} (${count})`,
    onlyRightTitle: (username, count) => `Only @${username} (${count})`,
    noSharedSkills: "No shared unlocked skills found.",
    noUniqueSkills: "No unique skills.",
    analysisSteps: [
      "Scanning skill trees & branches...",
      "Calculating category depth & XP weights...",
      "Determining leading profile...",
    ],
    scanErrorFallback: "An error occurred while scanning the comparison profile.",
  },
  drawer: {
    closeAria: "Close inspector drawer",
    cardView: "Card",
    skillsView: "Skills",
    compareWithSelf: "Compare with Me",
    viewOnGithub: "GitHub",
    reposScanned: (count) => `${count} ${count === 1 ? "repo" : "repos"} scanned`,
    unlockedSummary: (unlocked, total, pct) =>
      `${unlocked}/${total} Skills Unlocked (${pct}%)`,
    noUnlockedSkills: "No unlocked skills yet.",
    xpUnit: "XP",
  },
};

export const DICTIONARIES: Record<Locale, Dictionary> = {
  tr: TR_DICT,
  en: EN_DICT,
};
