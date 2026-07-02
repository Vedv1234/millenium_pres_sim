package com.millenium.presidentsim.domain.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mutable snapshot of the whole game world. One instance per active save.
 * Time is tracked in months elapsed from start; year/monthOfYear are derived.
 */
public class GameState {
    public String saveId;
    public int month;
    public String playerCountryId;
    public Map<String, CountryState> countries = new HashMap<>();
    public Relations relations = new Relations();
    public List<Treaty> treaties = new ArrayList<>();
    public List<War> wars = new ArrayList<>();
    public List<Summit> summits = new ArrayList<>();
    public List<GameEvent> pendingEvents = new ArrayList<>();
    public List<NewsItem> news = new ArrayList<>();
    public List<Sanction> sanctions = new ArrayList<>();
    public List<Loan> loans = new ArrayList<>();
    public List<Election> elections = new ArrayList<>();
    public List<Achievement> achievements = new ArrayList<>();
    public int warsDeclaredByPlayer;
    public int warsWonByPlayer;
    public int successfulSpyOps;

    // Difficulty
    public Difficulty difficulty = Difficulty.NORMAL;

    // Cabinet — up to 3 hired advisors
    public List<AdvisorType> advisors = new ArrayList<>();

    // Climate
    public int pollution;  // 0..100; rises with coal/oil, falls with garden/solar/tech

    // Propaganda — diminishing returns counter
    public int propagandaPushesThisYear;

    // Resource market — one sale per turn
    public int lastResourceSaleMonth = -1;

    // Coup risk — months consecutively under approval=20
    public int monthsUnderCoupApproval;

    // Ideology
    public Ideology ideology = Ideology.DEMOCRACY;

    // Nuclear
    public int nukes;                              // warhead count (= active NUCLEAR_SILO buildings × 2)
    public boolean nuclearStrikeUsedThisGame;

    // World events
    public List<HostedWorldEvent> hostedWorldEvents = new ArrayList<>();

    // State media
    public boolean stateMediaOn;

    // Stock market
    public int marketIndex = 1000;

    // Population (player country tracked here; AI countries use basePopulation unchanged)
    public long playerPopulation;    // set to country.population on newGame

    // Inflation (0..100; represents annual % rate × 2 — so 10 = 5% real inflation)
    public int inflation;
    public int interestRatePolicy;   // 0=low, 1=normal, 2=high; higher fights inflation but slows GDP

    // Legacy score (computed at game-over)
    public int legacyScore;

    // Space race
    public List<String> spaceMilestonesCompleted = new ArrayList<>();  // milestone enum names
    public SpaceProgress activeSpaceMission;  // null if none

    // Corruption (0..100)
    public int corruption;

    // Conscription
    public boolean conscriptionActive;

    // Tourism (computed each tick, stored for display)
    public long monthlyTourismRevenue;

    // Education index 0..100
    public int educationIndex;

    // Healthcare rating 0..100
    public int healthcareRating;

    // Rebellion (null = no active rebellion)
    public Rebellion activeRebellion;

    // UN Security Council seat
    public boolean hasUNSeat;
    public int lastVetoMonth = -999;  // month last veto was used

    // Multilateral embargo — IDs of countries under multilateral embargo (allies join)
    public List<String> multiEmbargoes = new ArrayList<>();

    // Diaspora
    public long diasporaSize;        // citizens living abroad
    public long diasporaRemittances; // monthly income (computed each tick)

    // Black market
    public boolean blackMarketActive;
    public long blackMarketIncome;   // monthly (displayed)

    // Constitutional amendments — max 3 passed per game
    public List<String> amendments = new ArrayList<>();  // Amendment enum names

    // Credit rating (computed each tick)
    public CreditRating creditRating = CreditRating.A;

    // Civil liberties 0..100
    public int civilLiberties = 50;

    // Natural resource deposits (permanent, discovered by event)
    public List<NaturalDeposit> naturalDeposits = new ArrayList<>();

    // Media empire — power 0..100
    public int mediaPower;
    public int mediaOutlets;

    // Foreign aid cooldowns (targetId -> month last aided)
    public Map<String, Integer> foreignAidCooldowns = new HashMap<>();

    // Covert regime changes attempted (target IDs)
    public List<String> regimeChangesAttempted = new ArrayList<>();

    // National holidays declared (max 2) — HolidayType enum names
    public List<String> holidays = new ArrayList<>();

    // Debt restructuring cooldown
    public int lastRestructureMonth = -999;

    // Diplomatic visits cooldown
    public int lastVisitMonth = -999;

    // Military branches (player only — AI uses flat military int)
    public MilitaryBranches branches = new MilitaryBranches();

    // Commodity market
    public CommodityStock commodities = new CommodityStock();

    // Airline route count (computed each tick)
    public int airlineRoutes;

    // Intel reports (from successful spy ops)
    public List<IntelReport> intelReports = new ArrayList<>();

    // Faction approval
    public FactionApproval factions = new FactionApproval();

    // Cyber attack cooldowns (targetId -> last attack month)
    public Map<String, Integer> cyberCooldowns = new HashMap<>();

    // Cultural influence / soft power 0..100
    public int culturalInfluence;

    // Refugee camps
    public List<RefugeeCamp> refugeeCamps = new ArrayList<>();

    // Arms deal cooldowns (targetId -> last deal month)
    public Map<String, Integer> armsDealCooldowns = new HashMap<>();

    // National anthem (null = not yet composed)
    public AnthemTheme anthemTheme;

    // Secret society encounters
    public int secretSocietyEncounters;
    public boolean secretSocietyBetrayalPending;

    // Weather
    public Weather currentWeather = Weather.CLEAR;

    // Political parties (opposition)
    public List<PoliticalParty> parties = new ArrayList<>();

    // Trade bloc (null if not in one)
    public TradeBloc tradeBloc;

    // Infrastructure decay — tracked per-building via Building.completedMonth + this flag
    public boolean decaySystemActive = true;

    // Legacy project (null = not started; finishMonth set when started)
    public LegacyProject legacyProjectType;
    public int legacyProjectFinishMonth;
    public boolean legacyProjectComplete;

    // Diplomatic immunity
    public boolean diplomaticImmunityGranted;

    // Proxy wars (max 2 active)
    public List<ProxyWar> proxyWars = new ArrayList<>();

    // Sovereign wealth fund
    public SovereignFund sovereignFund = new SovereignFund();

    // Propaganda radio
    public boolean propagandaRadioBuilt;

    // Migration tracking
    public int lastMigrationMonth = -999;

    // Cabinet reshuffle
    public int lastReshuffleMonth = -999;

    // Public opinion polls
    public List<OpinionPoll> polls = new ArrayList<>();

    // Emergency powers
    public boolean emergencyActive;
    public int emergencyStartMonth = -999;
    public int lastEmergencyEndMonth = -999;

    // Trade tariffs
    public TariffLevel tariffLevel = TariffLevel.FREE_TRADE;

    // Domestic surveillance
    public boolean surveillanceActive;

    // Energy independence 0..100 (computed)
    public int energyIndex;

    // Foreign embassies (country IDs where we have an embassy)
    public List<String> embassies = new ArrayList<>();

    // Military parade
    public int lastParadeMonth = -999;

    // Food security 0..100
    public int foodSecurity = 50;

    // Nobel Peace Prize
    public boolean peacePrizeAwarded;
    public int consecutiveHighApprovalMonths;  // for prize tracking

    // Leaflet drops cooldowns (warOpponentId -> lastDropMonth)
    public Map<String, Integer> leafletCooldowns = new HashMap<>();

    // Assassination plot tracking
    public int assassinationAttemptsSurvived;

    // Print money cooldown
    public int lastPrintMonth = -999;

    // War crimes — list of country IDs convicted
    public List<String> warCrimesConvictions = new ArrayList<>();
    public boolean warCrimesAgainstPlayer;

    // Diplomatic marriage (null = none active)
    public String marriagePartnerId;

    // Think tanks (0..3)
    public int thinkTankCount;

    // Refugee resettlement cooldown
    public int lastResettlementMonth = -999;

    // Piracy
    public boolean piracyActive;
    public boolean antiPiracyDeployed;

    // Doomsday clock (0=safe, 12=midnight catastrophe)
    public int doomsdayClock = 6;

    // National museum
    public boolean museumBuilt;

    // Black ops budget (0=off, 1..5 = $M diverted per month)
    public int blackOpsBudget;

    // Brain gain program
    public boolean brainGainActive;
    public int brainGainFinishMonth;

    // Trade caravans (computed)
    public int tradeCaravanCount;
    public long tradeCaravanIncome;

    // Census
    public int lastCensusMonth = -999;
    public int censusUrbanPct;       // 0..100
    public int censusLiteracyPct;    // 0..100
    public int censusUnemploymentPct;// 0..100

    // Foreign Intelligence Agency (FIA) level 0=none, 1-3
    public int fiaLevel;

    // National debt ceiling
    public long nationalDebt;        // cumulative
    public long debtCeiling = 100_000_000L; // starts at $100M
    public boolean austerityActive;

    // Climate accords
    public boolean climateAccordSigned;
    public List<String> climateAccordMembers = new ArrayList<>(); // country IDs

    // State funeral
    public String pendingFuneralLeaderId; // country ID of deceased leader, null = none pending
    public int funeralMonth = -999;

    // Underground economy
    public long undergroundGdp;      // shadow economy size
    public boolean undergroundCrackdownActive;

    // National lottery
    public boolean lotteryActive;
    public long lotteryMonthlyIncome; // computed each tick

    // Back-channel diplomacy cooldowns (targetId -> month last attempted)
    public Map<String, Integer> backChannelCooldowns = new HashMap<>();

    // Tourism campaign
    public boolean tourismCampaignActive;
    public int tourismCampaignEndMonth;

    // Water crisis
    public int waterScarcity;          // 0..100 (0=fine, 100=catastrophic)
    public int desalinationPlants;     // permanent infrastructure count

    // National guard
    public boolean nationalGuardActive;

    // Media censorship
    public boolean mediaCensorshipActive;

    // National airline
    public boolean nationalAirlineActive;
    public long airlineRevenue; // computed each tick

    // Arms limitation treaty
    public boolean armsLimitationSigned;
    public List<String> armsLimitationMembers = new ArrayList<>();
    public int armsLimitationMilitaryCap; // player's military cap when signed

    // Population policy
    public PopulationPolicy populationPolicy = PopulationPolicy.NEUTRAL;

    // Cyber defense grid (0..3)
    public int cyberDefenseLevel;

    // Heritage sites (up to 3)
    public int heritageSiteCount;

    // Political asylum grants (source country ID -> month granted)
    public Map<String, Integer> asylumGrants = new HashMap<>();

    // Public transit (0..3)
    public int transitLevel;

    // State religion
    public StateReligion stateReligion = StateReligion.NONE;

    // Foreign students program
    public boolean foreignStudentsActive;
    public long studentTuitionIncome; // computed

    // Border wall
    public boolean borderWallBuilt;

    // National sports league
    public boolean sportsLeagueActive;
    public int lastChampionshipMonth = -999;

    // Pandemic preparedness (0..3)
    public int pandemicPrepLevel;

    // National archives
    public boolean archivesBuilt;

    // Intelligence sharing alliance
    public boolean intelAllianceActive;
    public List<String> intelAllianceMembers = new ArrayList<>();

    // Currency peg (null = no peg, otherwise country ID pegged to)
    public String currencyPegTargetId;

    // Disaster relief agency (0..3)
    public int disasterReliefLevel;

    // Diplomatic envoys (country ID -> month assigned)
    public Map<String, Integer> envoys = new HashMap<>();

    // National brand (null = not chosen, permanent once set)
    public NationalBrand nationalBrand;

    // Whistleblower system
    public boolean whistleblowerActive;

    // Foreign military base
    public boolean foreignBaseActive;
    public String foreignBaseAllyId; // country ID hosting the base

    // National pension fund
    public boolean pensionFundActive;

    // Space tourism
    public boolean spaceTourismActive;
    public long spaceTourismRevenue; // computed

    // Digital currency
    public boolean digitalCurrencyActive;

    // Free trade zone
    public boolean freeTradeZoneActive;

    // National service program
    public NationalServiceType nationalService = NationalServiceType.NONE;

    // Offshore banking haven
    public boolean offshoreBankingActive;

    // Energy export
    public boolean energyExportActive;
    public long energyExportRevenue; // computed

    // National health insurance
    public boolean healthInsuranceActive;

    // Propaganda film studio
    public boolean filmStudioBuilt;

    // Federal reserve system
    public boolean federalReserveEstablished;

    // Agricultural subsidy
    public boolean agriSubsidyActive;

    // Cyber espionage ring (passive, auto when cyberDef >= 2)
    public boolean cyberEspionageRingActive;

    // National monument
    public boolean monumentBuilt;

    // Refugee integration (count of integrated camps)
    public int refugeesIntegrated;

    // Trade sanctions coalition
    public List<String> sanctionCoalitionTargets = new ArrayList<>();

    // War bonds (issueMonth -> repaymentRemainingMonths, only active after war ends)
    public int warBondsIssued;        // count of active issues (max 3)
    public long warBondDebtRemaining; // total owed
    public int warBondRepayMonths;    // months left to repay

    // Climate engineering
    public boolean climateEngineeringActive;

    // Public housing (0..3)
    public int publicHousingLevel;

    // Mercenary contracts (expiry months)
    public List<Integer> mercenaryContracts = new ArrayList<>(); // each = expiry month

    // Diplomatic gift cooldowns (targetId -> month last gifted)
    public Map<String, Integer> giftCooldowns = new HashMap<>();

    // Underground bunker
    public boolean bunkerBuilt;

    // Veterans affairs
    public int warsFoughtTotal;       // incremented when wars end
    public boolean veteransFundingActive;

    // Covert assassination cooldown
    public int lastAssassinationAttemptMonth = -999;

    // National reserve corps
    public boolean reserveCorpsBuilt;

    // Debt-for-nature swap cooldown
    public int lastDebtNatureSwapMonth = -999;

    // Technology export bans (target country IDs)
    public List<String> techExportBans = new ArrayList<>();

    // Succession planning
    public SuccessorType successor;          // null = none appointed
    public boolean successorUsed;            // true after saving from assassination

    // International court
    public int lastCourtCaseMonth = -999;

    // Resource stockpile (commodity name -> units held)
    public Map<String, Integer> resourceStockpile = new HashMap<>();

    // Infrastructure maintenance fund
    public boolean maintenanceFundActive;

    // Diplomatic boycotts (target country IDs)
    public List<String> diplomaticBoycotts = new ArrayList<>();

    // Cyber insurance
    public boolean cyberInsuranceActive;

    // Election campaign fund (invested this cycle)
    public long campaignFundInvested;

    // National firewall
    public boolean nationalFirewallActive;

    // Trade route sabotage cooldowns (targetId -> month)
    public Map<String, Integer> sabotageCooldowns = new HashMap<>();

    // Gold standard
    public boolean goldStandardActive;

    // International aid agency
    public boolean aidAgencyActive;

    // Emergency stimulus
    public int lastStimulusMonth = -999;
    public int stimulusEndMonth;

    // Martial law
    public boolean martialLawActive;
    public int martialLawStartMonth = -999;

    // Asteroid mining
    public boolean asteroidMiningLaunched;
    public int asteroidMiningCompleteMonth;
    public boolean asteroidMiningProducing;

    // Cultural exchange cooldowns (targetId -> month)
    public Map<String, Integer> culturalExchangeCooldowns = new HashMap<>();

    // National ID system
    public boolean nationalIdBuilt;

    // Foreign direct investment
    public boolean fdiPolicyActive;

    // Presidential library
    public boolean presidentialLibraryBuilt;

    // Constitutional convention
    public boolean conventionCalled;
    public int conventionCompleteMonth;
    public ConstitutionalReform conventionReform; // null until chosen
    public boolean electionsAbolished;
    public int maxGameMonthsExtension;

    // Arms manufacturing
    public boolean armsFactoryActive;

    // Doomsday vault
    public boolean doomsdayVaultBuilt;

    // Crypto mining
    public boolean cryptoMiningActive;

    // Crisis hotline
    public int lastHotlineMonth = -999;
    public int hotlineProtectionEndMonth;

    // Retirement savings fund
    public boolean retirementFundActive;
    public int retirementFundMonthsInvested;

    // Alien signal
    public boolean alienSignalReceived;
    public boolean alienSignalResolved;

    // World government
    public boolean worldGovernmentActive;
    public boolean worldGovernmentAttempted;

    // Economic union (upgrade from trade bloc)
    public boolean economicUnionActive;

    // Presidential memoir
    public boolean memoirWritten;

    // Emergency broadcast system
    public boolean emergencyBroadcastBuilt;

    // Summit of the century
    public boolean megaSummitHeld;

    // Space colony
    public boolean spaceColonyLaunched;
    public int spaceColonyCompleteMonth;
    public boolean spaceColonyProducing;

    // Nuclear disarmament
    public boolean nukeDisarmamentSigned;

    // Corruption investigation chain (0=none, 1=inquiry, 2=investigation, 3=impeachment)
    public int corruptionInvestigationStage;

    // Royal heir
    public boolean hasHeir;

    // Global health initiative
    public boolean globalHealthActive;

    // Time capsules (0..3)
    public int timeCapsuleCount;

    // Amnesty program
    public boolean amnestyGranted;

    // Terraforming
    public boolean terraformLaunched;
    public int terraformCompleteMonth;
    public boolean terraformComplete;

    // National disaster fund
    public boolean disasterFundFilled;

    // Cultural revolution
    public boolean culturalRevolutionAttempted;

    // National referendum
    public int lastReferendumMonth = -999;

    // Doomsday override
    public boolean doomsdayOverrideUsed;

    // Legacy breakdown (computed at game end)
    public String legacyBreakdown;

    // Double agents (source country IDs of flipped spies)
    public List<String> doubleAgents = new ArrayList<>();

    // Climate catastrophe tracking
    public int consecutiveHighPollutionMonths;
    public boolean climateCatastropheOccurred;

    // Trade wars (bilateral, target country IDs)
    public List<String> tradeWarTargets = new ArrayList<>();

    // Annual festival
    public int lastFestivalMonth = -999;

    // Citizen protection abroad
    public boolean citizenProtectionActive;

    // Endgame titles
    public List<String> endgameTitles = new ArrayList<>();

    // Emergency cabinet meeting
    public int lastCabinetMeetingMonth = -999;

    // Propaganda blitz
    public boolean propagandaBlitzActive;
    public int propagandaBlitzEndMonth;

    // Legacy speech
    public boolean legacySpeechGiven;

    // Economic espionage (targetId -> boost expiry month)
    public Map<String, Integer> econEspionageBoosts = new HashMap<>();
    public int lastEconEspionageMonth = -999;

    // Bankruptcy protection
    public boolean bankruptcyProtectionActive;
    public int bankruptcyProtectionEndMonth;

    // Diplomatic recall (recalled ambassador country IDs)
    public List<String> recalledAmbassadors = new ArrayList<>();

    // Super lottery draw
    public int lastSuperDrawMonth = -999;

    // Debt jubilee
    public boolean debtJubileeUsed;
    public int jubileeNoLoanUntilMonth;

    // Secret treaty
    public String secretAllyId;
    public int secretTreatyMonth = -999;

    // Economic recession tracking
    public int consecutiveGdpDropMonths;
    public long lastGdpSnapshot;
    public boolean recessionActive;

    // AI research lab
    public boolean aiLabBuilt;

    // Peace renegotiation (opponentId -> victory month)
    public Map<String, Integer> peaceRenegotiationWindows = new HashMap<>();

    // Live legacy preview (computed each turn)
    public int liveProjectedLegacy;

    // Propaganda counter cooldown
    public int lastPropCounterMonth = -999;

    // Golden Age
    public boolean goldenAgeActive;
    public int goldenAgeStreak;

    // Exile government
    public boolean exileGovernmentActive;

    // Coalition government
    public boolean coalitionActive;

    // Strategic reserve
    public long strategicReserve;

    // Naval blockades (target country IDs)
    public List<String> navalBlockades = new ArrayList<>();

    // Scientific prize
    public boolean sciencePrizeActive;

    // Diaspora bonds
    public long diasporaBondDebt;
    public int diasporaBondMonths;

    // National mourning cooldown
    public int lastMourningMonth = -999;

    // Budget planner allocation (percentages, sum 100)
    public int budgetMilitaryPct = 33;
    public int budgetEconomyPct = 34;
    public int budgetWelfarePct = 33;
    public boolean budgetPlanSet;

    // Approval history (last 12 months, for chart)
    public List<Integer> approvalHistory = new ArrayList<>();

    // Press conference cooldown
    public int lastPressConfMonth = -999;

    // State of the Union (annual)
    public int lastSotuMonth = -999;

    // Policy roulette cooldown
    public int lastRouletteMonth = -999;

    // Stock exchange (player market position)
    public int stockShares;          // number of index "shares" held
    public int stockBuyPrice;        // marketIndex when bought

    // Campaign debate cooldown
    public int lastDebateMonth = -999;

    // Round 42 interactive cooldowns
    public int lastHostageMonth = -999;
    public int lastPokerMonth = -999;
    public int lastQuizMonth = -999;
    public int lastParadeDesignMonth = -999;
    public boolean coupNightResolved;

    // Round 43 interactive
    public boolean oathTaken;
    public int lastInvestigationMonth = -999;
    public int lastCapitalMonth = -999;
    public int lastSeatingMonth = -999;
    public int lastMissileMonth = -999;

    // Round 44 interactive
    public int lastInterrogationMonth = -999;
    public int lastBombMonth = -999;
    public int lastAuctionMonth = -999;
    public int lastBorderMonth = -999;
    public boolean ipoCompleted;

    // Round 45 interactive
    public int lastCodeBreakerMonth = -999;
    public int lastVoteWhipMonth = -999;
    public int lastBanquetMonth = -999;
    public int lastTriageMonth = -999;
    public int lastGadgetMonth = -999;
    // Forecast bet (deferred resolution)
    public boolean forecastBetActive;
    public boolean forecastBetUp;
    public long forecastBetStake;
    public int forecastBetIndexSnapshot;

    // Round 46 interactive
    public int taxRate = 20;           // 0..50, monthly tax policy
    public boolean taxPolicySet;
    public int lastWhackMonth = -999;
    public int lastStandoffMonth = -999;
    public int lastScratchMonth = -999;
    public int lastSpeechMonth = -999;
    public int lastSwapMonth = -999;

    // Round 47 interactive
    public int lastDilemmaMonth = -999;
    public int lastIntelMemoryMonth = -999;
    public int lastPressSpinMonth = -999;
    public int lastTugMonth = -999;
    public int lastSlotsMonth = -999;
    public int lastPipelineMonth = -999;

    // Round 48 interactive
    public int lastSpyHuntMonth = -999;
    public int lastScalesMonth = -999;
    public int lastDiceMonth = -999;
    public int lastSloganMonth = -999;
    public int lastTriviaDuelMonth = -999;
    public boolean flagDesigned;

    // Round 49 interactive
    public int lastMemoryMatchMonth = -999;
    public int lastLockPickMonth = -999;
    public int lastHangmanMonth = -999;
    public int lastConstellationMonth = -999;
    public int lastHighLowMonth = -999;

    // Round 50 interactive
    public int lastElectionMapMonth = -999;
    public int lastHeistMonth = -999;
    public int lastSonarMonth = -999;
    public int lastEscapeMonth = -999;
    public int lastVaccineMonth = -999;
    public int lastTightropeMonth = -999;

    // Round 51 interactive
    public int lastTicTacToeMonth = -999;
    public int lastLightsOutMonth = -999;
    public int lastCaesarMonth = -999;
    public int lastSpotOddMonth = -999;
    public int lastStackerMonth = -999;
    public int lastFishingMonth = -999;

    // Round 52 interactive
    public int lastHanoiMonth = -999;
    public int lastMathMonth = -999;
    public int lastPlinkoMonth = -999;
    public int lastDartsMonth = -999;
    public int lastRhythmMonth = -999;
    public int lastTradeRouteMonth = -999;

    // Round 53 interactive
    public int lastConnect4Month = -999;
    public int lastAnagramMonth = -999;
    public int lastSequenceMonth = -999;
    public int lastEmojiMonth = -999;
    public int lastMazeMonth = -999;
    public int lastTrueFalseMonth = -999;

    // Round 54 interactive
    public int lastBlackjackMonth = -999;
    public int lastMastermindMonth = -999;
    public int lastWordSearchMonth = -999;
    public int lastSudokuMonth = -999;
    public int lastCrosswordMonth = -999;
    public int lastPrizeWheelMonth = -999;

    // Round 55 interactive
    public int lastCupMonth = -999;
    public int lastCoinMonth = -999;
    public int lastRiverMonth = -999;
    public int lastKimMonth = -999;
    public int lastTwentyQMonth = -999;
    public int lastPancakeMonth = -999;

    // Round 56 interactive
    public int lastYahtzeeMonth = -999;
    public int lastSnakesMonth = -999;
    public int lastSchulteMonth = -999;
    public int lastWordChainMonth = -999;
    public int lastMake24Month = -999;
    public int lastBingoMonth = -999;

    // Round 57 interactive
    public int lastMineMonth = -999;
    public int lastSlidingMonth = -999;
    public int lastLiarsDiceMonth = -999;
    public int lastRouletteTableMonth = -999;
    public int lastGuessGdpMonth = -999;
    public int lastNameNationMonth = -999;

    // Round 58 interactive
    public int lastMorseMonth = -999;
    public int lastColorMixMonth = -999;
    public int lastNonogramMonth = -999;
    public int lastCheckersMonth = -999;
    public int lastTelephoneMonth = -999;
    public int lastParlayMonth = -999;

    // Round 59 interactive
    public int lastKnapsackMonth = -999;
    public int lastDominoesMonth = -999;
    public int lastThreatRankMonth = -999;
    public int lastKnightMonth = -999;
    public int lastOddsEvensMonth = -999;
    public int lastCategoriesMonth = -999;

    // Round 60 interactive
    public int lastWordleMonth = -999;
    public int lastCapitalsMonth = -999;
    public int lastForgeryMonth = -999;
    public int lastAtcMonth = -999;
    public int lastTypoMonth = -999;
    public int lastMergeMonth = -999;

    // Round 61 interactive
    public int lastNimMonth = -999;
    public int lastRpslsMonth = -999;
    public int lastArmWrestleMonth = -999;
    public int lastMagic8Month = -999;
    public int lastNameYearMonth = -999;
    public int lastReflexMonth = -999;

    // Round 62 interactive
    public int lastReversiMonth = -999;
    public int lastBattleshipMonth = -999;
    public int lastPegMonth = -999;
    public int lastDotsBoxesMonth = -999;
    public int lastSokobanMonth = -999;
    public int lastMahjongMonth = -999;

    // Round 63 interactive
    public int lastPenaltyMonth = -999;
    public int lastLogicGridMonth = -999;
    public int lastClawMonth = -999;
    public int lastBalloonMonth = -999;
    public int lastSpellingMonth = -999;
    public int lastArcheryMonth = -999;

    // Round 64 interactive
    public int lastFroggerMonth = -999;
    public int lastTowerDefMonth = -999;
    public int lastFruitMonth = -999;
    public int lastJigsawMonth = -999;
    public int lastPlatesMonth = -999;
    public int lastBowlingMonth = -999;

    // Round 65 simulation systems
    public int happinessIndex = 50;          // computed each tick
    public int demoYouth = 50, demoElderly = 50, demoUrban = 50, demoRural = 50;
    public int transportLevel;               // 0..3
    public int lastLobbyMonth = -999;
    public boolean strategicReserveBuilt;
    public int reserveBarrels;               // 0..100
    public String lastReportCardGrade = "";  // set at elections

    // Round 66 simulation systems
    public int unemploymentRate = 12;        // computed each tick (%)
    public int ruleOfLaw = 50;               // 0..100
    public ImmigrationPolicy immigrationPolicy = ImmigrationPolicy.BALANCED;
    public int lastCarbonSaleMonth = -999;
    public int publicWageLevel = 2;          // 1=low,2=normal,3=high
    public int housingIndex = 50;            // 0..100 affordability

    // Round 67 systems
    public int tourismLevel = 30;            // 0..100 attractiveness/revenue
    public int cyberDefense = 40;            // 0..100 vs cyber attacks
    public int stockIndex = 1000;            // national bourse index points
    public long stockHoldings = 0;           // treasury $ invested in market
    public int nationalPride = 50;           // 0..100 sports/culture morale
    public int outbreakSeverity = 0;         // 0=none, 1..100 active disease
    public int lastLotteryMonth = -999;
    public int lastSportsMonth = -999;

    // Round 68 systems
    public int biodiversityIndex = 50;       // 0..100
    public int wildlifeReserves = 0;         // count of protected reserves
    public int recidivismRate = 40;          // 0..100 (lower is better)
    public boolean rehabProgramActive = false;
    public int mentalHealthIndex = 50;       // 0..100
    public boolean mentalHealthProgramActive = false;
    public int genderEqualityIndex = 50;     // 0..100
    public int lastEsportsMonth = -999;
    public int lastCulinaryMonth = -999;

    // Round 69 systems
    public int addictionRate = 25;           // 0..100 (lower is better)
    public boolean treatmentProgramActive = false;
    public int startupIndex = 30;            // 0..100
    public int automationLevel = 1;          // 0..3
    public boolean retrainingFunded = false;
    public int organDonorRate = 30;          // 0..100
    public int broadbandCoverage = 40;       // 0..100
    public int renewableShare = 20;          // 0..100 % of energy from renewables

    // Round 70 systems
    public int reputationIndex = 50;         // 0..100 global standing / soft power
    public int universityCount = 0;          // research/education multiplier
    public int portLevel = 1;                // 0..3 maritime trade capacity
    public long swfBalance = 0;              // sovereign wealth fund balance
    public int filmIndustryLevel = 0;        // 0..3
    public int lastBlockbusterMonth = -999;
    public int patentIndex = 30;             // 0..100 R&D commercialization

    // Round 71 systems
    public int crimeRate = 35;               // 0..100 (lower is better)
    public boolean communityPolicingActive = false;
    public boolean centralBankIndependent = false;
    public int seaWallLevel = 0;             // 0..3 coastal defenses
    public int satelliteCount = 0;           // 0..4 orbital network
    public int ruralDevIndex = 40;           // 0..100
    public int urbanPlanningIndex = 40;      // 0..100

    // Round 72 systems
    public int pressFreedomIndex = 50;       // 0..100
    public int judiciaryIndependence = 50;   // 0..100
    public int lastJusticeMonth = -999;
    public int forestCover = 40;             // 0..100
    public int biotechLevel = 0;             // 0..3
    public int currencyStrength = 50;        // 0..100
    public int industrialIndex = 40;         // 0..100 civilian manufacturing base

    // Round 73 systems
    public int fertilityRate = 50;           // 0..100 (proxy for births)
    public boolean familyIncentivesActive = false;
    public int hospitalCount = 1;            // healthcare capacity
    public int bigTechPower = 40;            // 0..100 unchecked tech sector power
    public int spaceProgramLevel = 0;        // 0..3
    public int lastMissionMonth = -999;
    public int inclusionIndex = 50;          // 0..100 social inclusion
    public int fisheryHealth = 60;           // 0..100 sustainable fish stocks
    public int fishingQuota = 1;             // 0=closed,1=moderate,2=aggressive

    // Round 74 systems
    public int nuclearPlants = 0;            // 0..4
    public int inequalityIndex = 50;         // 0..100 (higher is worse)
    public int landReformIndex = 30;         // 0..100
    public int lifestyleHealth = 50;         // 0..100 (higher = healthier population)
    public int financialInclusion = 40;      // 0..100
    public int religiousHarmony = 60;        // 0..100
    public int artsSceneLevel = 0;           // 0..3
    public int lastGalaMonth = -999;

    // Round 75 systems
    public int railNetworkLevel = 0;         // 0..3 high-speed rail
    public int sezCount = 0;                 // 0..4 special economic zones
    public int carbonTaxLevel = 0;           // 0..3
    public int skilledMigrationIndex = 30;   // 0..100 talent inflow
    public boolean anticorruptionAgencyActive = false;
    public int electoralIntegrity = 60;      // 0..100

    // Round 76 — interactive minigame cooldowns/state
    public int lastCoinFlipMonth = -999;
    public int lastCabinetVoteMonth = -999;
    public int lastLotteryPickMonth = -999;
    public int lastPressQuizMonth = -999;
    public int lastDiceDiploMonth = -999;
    public int lastOracleMonth = -999;
    public int coinFlipWins = 0;
    public int oracleConsultations = 0;

    // Round 77 — interactive minigame cooldowns/state
    public int lastDartTournamentMonth = -999;
    public int lastBalloonPopMonth = -999;
    public int lastCharmGridMonth = -999;
    public int lastStatueMonth = -999;
    public int lastThemeParkMonth = -999;
    public int statueCount = 0;
    public int themeParkCount = 0;

    // Round 78 — interactive minigame cooldowns/state
    public int lastPancakeFlipMonth = -999;
    public int lastDerbyMonth = -999;
    public int lastSkydiveMonth = -999;
    public int lastKaraokeMonth = -999;
    public int lastMixologyMonth = -999;
    public int lastCircusMonth = -999;
    public int derbyWinnings = 0;
    public int circusBoxOffice = 0;

    public int lastWilliamTellMonth = -999;
    public int lastHeliTourMonth = -999;
    public int lastWineTastingMonth = -999;
    public int lastFalconryMonth = -999;
    public int lastMasqueradeMonth = -999;
    public int totalFishCaught = 0;
    public int masqueradeBalls = 0;

    // Round 80 — interactive minigame cooldowns/state
    public int lastGrandPrixMonth = -999;
    public int lastRoyalHuntMonth = -999;
    public int lastCourtTrialMonth = -999;
    public int lastAnthemMemoryMonth = -999;
    public int lastTournamentMonth = -999;
    public int lastStargazingMonth = -999;
    public int grandPrixPodiums = 0;
    public int huntTrophies = 0;
    public int tournamentTitles = 0;

    // Round 81 — interactive minigame cooldowns/state
    public int lastRocketLaunchMonth = -999;
    public int lastStateDinnerMonth = -999;
    public int lastCastleSiegeMonth = -999;
    public int lastKiteFestivalMonth = -999;
    public int lastDragonEggMonth = -999;
    public int lastVolcanoCrisisMonth = -999;
    public int rocketsLaunched = 0;
    public int dragonsHatched = 0;

    // Round 82 — interactive minigame cooldowns/state
    public int lastNavalReviewMonth = -999;
    public int lastPantomimeMonth = -999;
    public int lastTeaCeremonyMonth = -999;
    public int lastGardenDesignMonth = -999;
    public int lastZooExhibitMonth = -999;
    public int lastMagicShowMonth = -999;
    public int gardensDesigned = 0;
    public int zooExhibits = 0;

    // Round 83 — interactive minigame cooldowns/state
    public int lastIceCreamMonth = -999;
    public int lastBobsledMonth = -999;
    public int lastCaravanMonth = -999;
    public int lastSwimMeetMonth = -999;
    public int lastSummitClimbMonth = -999;
    public int lastHoneyHarvestMonth = -999;
    public int summitsClimbed = 0;
    public int caravanProfit = 0;

    // Round 84 — interactive minigame cooldowns/state
    public int lastOrchestraMonth = -999;
    public int lastHighSpeedLineMonth = -999;
    public int lastCoinMintMonth = -999;
    public int lastArcadeMonth = -999;
    public int lastFilibusterMonth = -999;
    public int lastBazaarMonth = -999;
    public int orchestraConcerts = 0;
    public int coinsMinted = 0;

    // Round 85 — interactive minigame cooldowns/state
    public int lastAirshowMonth = -999;
    public int lastMuralMonth = -999;
    public int lastBakeryMonth = -999;
    public int lastPilgrimageMonth = -999;
    public int lastArchaeologyMonth = -999;
    public int lastPinballMonth = -999;
    public int muralsPainted = 0;
    public int archaeoFinds = 0;

    // Round 86 — interactive minigame cooldowns/state
    public int lastChiliCookoffMonth = -999;
    public int lastDroneDisplayMonth = -999;
    public int lastRoastMonth = -999;
    public int lastTourDeNationMonth = -999;
    public int lastSpaTreatmentMonth = -999;
    public int auctionsWon = 0;
    public int spaVisits = 0;

    // Round 87 — interactive minigame cooldowns/state
    public int lastBlacksmithMonth = -999;
    public int lastTrainHeistMonth = -999;
    public int lastButterflyMonth = -999;
    public int lastTreasureHuntMonth = -999;
    public int lastMirrorMazeMonth = -999;
    public int lastDisasterConvoyMonth = -999;
    public int treasureChestsFound = 0;
    public int blacksmithMasterworks = 0;

    // Round 88 — interactive minigame cooldowns/state
    public int lastObservatoryMonth = -999;
    public int lastTapestryMonth = -999;
    public int lastPotteryMonth = -999;
    public int lastPenPalMonth = -999;
    public int lastMarchingBandMonth = -999;
    public int lastHarvestFestivalMonth = -999;
    public int observatoryDiscoveries = 0;
    public int tapestriesWoven = 0;

    // Round 89 — interactive minigame cooldowns/state
    public int lastDemolitionMonth = -999;
    public int lastCurlingMonth = -999;
    public int lastRollerDiscoMonth = -999;
    public int lastIndieFilmMonth = -999;
    public int lastScooterTourMonth = -999;
    public int lastYogaRetreatMonth = -999;
    public int demolitionVictories = 0;
    public int indieFilmPremieres = 0;

    // Round 90 — interactive minigame cooldowns/state
    public int lastSubRescueMonth = -999;
    public int lastVolleyballMonth = -999;
    public int lastRoboticsMonth = -999;
    public int lastScienceFairMonth = -999;
    public int lastLumberjackMonth = -999;
    public int lastAsteroidMiningMonth = -999;
    public int subRescues = 0;
    public int asteroidMiningRuns = 0;

    // Round 91 — interactive minigame cooldowns/state
    public int lastVoiceAuditionsMonth = -999;
    public int lastChariotRaceMonth = -999;
    public int lastAquariumMonth = -999;
    public int lastTriviaNightMonth = -999;
    public int lastVineyardHarvestMonth = -999;
    public int lastSandMandalaMonth = -999;
    public int aquariumExhibits = 0;
    public int mandalasComplete = 0;

    // Round 92 — interactive minigame cooldowns/state
    public int lastCrabCatchMonth = -999;
    public int lastIceSculptingMonth = -999;
    public int lastYoYoMonth = -999;
    public int lastMountainTrainMonth = -999;
    public int lastLanternFestivalMonth = -999;
    public int lastBackgammonMonth = -999;
    public int iceSculpturesCarved = 0;
    public int lanternFestivalsHosted = 0;

    // Round 93 — interactive minigame cooldowns/state
    public int lastRegattaMonth = -999;
    public int lastCoasterDesignMonth = -999;
    public int lastDinoParkMonth = -999;
    public int lastMonasteryChantsMonth = -999;
    public int lastBuskersFestivalMonth = -999;
    public int lastBoxingMatchMonth = -999;
    public int coasterDesignsBuilt = 0;
    public int dinoParksOpened = 0;

    // Round 94 — interactive minigame cooldowns/state
    public int lastBalloonRaceMonth = -999;
    public int lastHonorGuardMonth = -999;
    public int lastSunflowerMazeMonth = -999;
    public int lastJazzJamMonth = -999;
    public int lastOffRoadRallyMonth = -999;
    public int lastCrossbowMonth = -999;
    public int balloonRaceWins = 0;
    public int crossbowBullseyes = 0;

    // Round 95 — interactive minigame cooldowns/state
    public int lastSushiMasterMonth = -999;
    public int lastPoloMatchMonth = -999;
    public int lastSymphonyMonth = -999;
    public int lastMarsMissionMonth = -999;
    public int lastWingsuitMonth = -999;
    public int lastSandCastleMonth = -999;
    public int marsLandings = 0;
    public int sushiOmakase = 0;

    // Round 96 — interactive minigame cooldowns/state
    public int lastDolphinShowMonth = -999;
    public int lastBonsaiMonth = -999;
    public int lastRapBattleMonth = -999;
    public int lastSlalomMonth = -999;
    public int lastPagodaMonth = -999;
    public int lastGlassBlowingMonth = -999;
    public int pagodasBuilt = 0;
    public int bonsaisTrained = 0;

    // Round 97 — interactive minigame cooldowns/state
    public int lastMuseumAcqMonth = -999;
    public int lastIceHockeyMonth = -999;
    public int lastSkylinePhotoMonth = -999;
    public int lastStainedGlassMonth = -999;
    public int lastMatryoshkaMonth = -999;
    public int lastSurfContestMonth = -999;
    public int museumArtifacts = 0;
    public int stainedGlassWindows = 0;

    // Round 98 — interactive minigame cooldowns/state
    public int lastCalligraphyMonth = -999;
    public int lastEditorialMonth = -999;
    public int lastOrigamiMonth = -999;
    public int lastGeyserParkMonth = -999;
    public int lastBoulderingMonth = -999;
    public int calligraphyScrolls = 0;
    public int origamiCranes = 0;

    // Round 99 — interactive minigame cooldowns/state
    public int lastCathedralBellsMonth = -999;
    public int lastDressageMonth = -999;
    public int lastFencingMonth = -999;
    public int lastMushroomForageMonth = -999;
    public int lastDragonBoatMonth = -999;
    public int lastSafariMonth = -999;
    public int dragonBoatWins = 0;
    public int safariReservesOpened = 0;

    // Round 100 — interactive minigame cooldowns/state
    public int lastPodcastMonth = -999;
    public int lastMarathonMonth = -999;
    public int lastSteamLocoMonth = -999;
    public int lastSatConstellationMonth = -999;
    public int lastSwatDrillMonth = -999;
    public int lastCoopFoundingMonth = -999;
    public int podcastSeasons = 0;
    public int coopsFounded = 0;

    // Round 101 — interactive minigame cooldowns/state
    public int lastBullfightMonth = -999;
    public int lastAkashicMonth = -999;
    public int lastTriathlonMonth = -999;
    public int lastAuroraFestivalMonth = -999;
    public int lastSteeplechaseMonth = -999;
    public int lastBmxParkMonth = -999;
    public int akashicScrollsCollected = 0;
    public int bmxParksOpened = 0;

    // Round 102 — interactive minigame cooldowns/state
    public int lastBuglerMonth = -999;
    public int lastFireworksMonth = -999;
    public int lastLatteArtMonth = -999;
    public int lastEagleRehabMonth = -999;
    public int lastWhaleWatchMonth = -999;
    public int lastPinataMonth = -999;
    public int eaglesReleased = 0;
    public int fireworksFestivals = 0;

    // Round 103 — interactive minigame cooldowns/state
    public int lastVrArcadeMonth = -999;
    public int lastStupaMonth = -999;
    public int lastShowJumpingMonth = -999;
    public int lastHotPepperMonth = -999;
    public int lastCableCarMonth = -999;
    public int lastSkydiveFormMonth = -999;
    public int vrArcadeOpenings = 0;
    public int stupasBuilt = 0;

    // Round 104 — interactive minigame cooldowns/state
    public int lastCricketMatchMonth = -999;
    public int lastBaseJumpMonth = -999;
    public int lastSteampunkMonth = -999;
    public int lastSandGardenMonth = -999;
    public int lastTramcarMonth = -999;
    public int lastCarillonMonth = -999;
    public int cricketCenturies = 0;
    public int tramcarsRestored = 0;

    // Round 105 — interactive minigame cooldowns/state
    public int lastViolinMakerMonth = -999;
    public int lastCastleTourMonth = -999;
    public int lastStonemasonMonth = -999;
    public int lastMonasteryBrewMonth = -999;
    public int lastBeatBoxMonth = -999;
    public int lastCavalryChargeMonth = -999;
    public int violinsCrafted = 0;
    public int castleToursHosted = 0;

    // Round 106 — interactive minigame cooldowns/state
    public int lastLighthouseMonth = -999;
    public int lastCrosswordFinalMonth = -999;
    public int lastAquariumFeedMonth = -999;
    public int lastQuillSaleMonth = -999;
    public int lastPipeOrganMonth = -999;
    public int lastArchitectureMonth = -999;
    public int lighthousesRestored = 0;
    public int architectureContestsHeld = 0;

    // Round 107 — interactive minigame cooldowns/state
    public int lastSyncSwimMonth = -999;
    public int lastTalkShowMonth = -999;
    public int lastAntiqueApprMonth = -999;
    public int lastMaglevMonth = -999;
    public int lastSpaceTourismMonth = -999;
    public int talkShowSeasons = 0;
    public int spaceTouristsLaunched = 0;

    // Round 108 — interactive minigame cooldowns/state
    public int lastPenguinMigrationMonth = -999;
    public int lastPicklePackMonth = -999;
    public int lastPonyExpressMonth = -999;
    public int lastMiningCartMonth = -999;
    public int lastChildrensChoirMonth = -999;
    public int lastGeishaMonth = -999;
    public int picklePacksShipped = 0;
    public int geishaPerformances = 0;

    // Round 109 — interactive minigame cooldowns/state
    public int lastTigerPatrolMonth = -999;
    public int lastFrescoMonth = -999;
    public int lastTreePlantingMonth = -999;
    public int lastFolkDanceMonth = -999;
    public int lastSkeetMonth = -999;
    public int lastEmbroideryMonth = -999;
    public int treesPlanted = 0;
    public int folkFestivalsHeld = 0;

    // Round 110 — interactive minigame cooldowns/state
    public int lastTrickRidingMonth = -999;
    public int lastLawnBowlingMonth = -999;
    public int lastSalsaCookoffMonth = -999;
    public int lastPearlHarvestMonth = -999;
    public int lastHangGlidingMonth = -999;
    public int lastCarouselBuildMonth = -999;
    public int pearlsHarvested = 0;
    public int carouselsBuilt = 0;

    // Round 111 — interactive minigame cooldowns/state
    public int lastFieldHockeyMonth = -999;
    public int lastSeaShantyMonth = -999;
    public int lastStatueCastMonth = -999;
    public int lastPhotoSafariMonth = -999;
    public int lastRadioDramaMonth = -999;
    public int lastLacquerBoxMonth = -999;
    public int statuesCast = 0;
    public int radioEpisodes = 0;

    // Round 112 — interactive minigame cooldowns/state
    public int lastSledDogMonth = -999;
    public int lastMountedArcheryMonth = -999;
    public int lastBbqSauceMonth = -999;
    public int lastSkeeBallMonth = -999;
    public int lastSuggestionBoxMonth = -999;
    public int lastWaxSealMonth = -999;
    public int sledDogWins = 0;
    public int waxSealsCommissioned = 0;

    // Round 113 — interactive minigame cooldowns/state
    public int lastMosqueRestoreMonth = -999;
    public int lastSolarSailMonth = -999;
    public int lastTeaPickMonth = -999;
    public int lastAerialAcroMonth = -999;
    public int lastPitStopMonth = -999;
    public int lastMarbleQuarryMonth = -999;
    public int mosquesRestored = 0;
    public int marbleBlocksQuarried = 0;

    // Round 114 — interactive minigame cooldowns/state
    public int lastSeaLionMonth = -999;
    public int lastGardenTeaMonth = -999;
    public int lastCustomsMonth = -999;
    public int lastCliffDiveMonth = -999;
    public int lastJadeCarvingMonth = -999;
    public int lastBeerHallMonth = -999;
    public int jadeArtifacts = 0;
    public int beerHallsOpened = 0;

    // Round 115 — interactive minigame cooldowns/state
    public int lastSubwayBuildMonth = -999;
    public int lastHorseWhispererMonth = -999;
    public int lastHeliRescueMonth = -999;
    public int lastTurtleNestingMonth = -999;
    public int lastFashionWeekMonth = -999;
    public int lastPolkaBandMonth = -999;
    public int subwayLinesBuilt = 0;
    public int fashionWeekSeasons = 0;

    // Round 116 — interactive minigame cooldowns/state
    public int lastKnifeThrowingMonth = -999;
    public int lastFoxHuntMonth = -999;
    public int lastTrebuchetMonth = -999;
    public int lastLotusPondMonth = -999;
    public int lastDragonDanceMonth = -999;
    public int lastIronChefMonth = -999;
    public int lotusPondsLaid = 0;
    public int dragonDanceTroupes = 0;

    // Round 117 — interactive minigame cooldowns/state
    public int lastDrumCircleMonth = -999;
    public int lastBridgeEngMonth = -999;
    public int lastCatCafeMonth = -999;
    public int lastFunicularMonth = -999;
    public int lastSkyLanternMonth = -999;
    public int lastDiscGolfMonth = -999;
    public int bridgesBuilt = 0;
    public int catCafesOpened = 0;

    // Round 118 — interactive minigame cooldowns/state
    public int lastJoustMonth = -999;
    public int lastApothecaryMonth = -999;
    public int lastSpiceMarketMonth = -999;
    public int lastLunarRoverMonth = -999;
    public int lastMariachiMonth = -999;
    public int lastWaxMuseumMonth = -999;
    public int joustsWon = 0;
    public int waxFiguresMolded = 0;

    // Round 119 — interactive minigame cooldowns/state
    public int lastSnowFortMonth = -999;
    public int lastSnakeCharmerMonth = -999;
    public int lastWindFarmMonth = -999;
    public int lastReefRestoreMonth = -999;
    public int lastPastaMasterMonth = -999;
    public int lastChocolateFactoryMonth = -999;
    public int windFarmsBuilt = 0;
    public int chocolateBatches = 0;

    // Round 120 — interactive minigame cooldowns/state
    public int lastDroneDeliveryMonth = -999;
    public int lastBirdwatchingMonth = -999;
    public int lastPublicLibraryMonth = -999;
    public int lastNavalAcademyMonth = -999;
    public int lastLighthouseWatchMonth = -999;
    public int lastCoffeeTastingMonth = -999;
    public int libraryWingsOpened = 0;
    public int navalCadetsTrained = 0;

    // Round 121 — interactive minigame cooldowns/state
    public int lastCampingTripMonth = -999;
    public int lastWeddingOfficiantMonth = -999;
    public int lastGymRoutineMonth = -999;
    public int lastTelegraphMonth = -999;
    public int lastPretzelVendorMonth = -999;
    public int lastDioramaMonth = -999;
    public int weddingsOfficiated = 0;
    public int dioramasBuilt = 0;

    // Round 122 — interactive minigame cooldowns/state
    public int lastFloristMonth = -999;
    public int lastCoachmanMonth = -999;
    public int lastWatercolorMonth = -999;
    public int lastFlyTyingMonth = -999;
    public int lastEngineerAppMonth = -999;
    public int lastDroneSquadMonth = -999;
    public int floristBouquets = 0;
    public int droneSquadOps = 0;

    // Round 123 — interactive minigame cooldowns/state
    public int lastGameNightMonth = -999;
    public int lastConfessionalMonth = -999;
    public int lastOtterPupMonth = -999;
    public int lastChimneySweepMonth = -999;
    public int lastBagpipeMonth = -999;
    public int lastHatMakerMonth = -999;
    public int gameNightsHosted = 0;
    public int hatsmadeBatches = 0;

    // Round 124 — interactive minigame cooldowns/state
    public int lastPostalSortMonth = -999;
    public int lastTownCrierMonth = -999;
    public int lastRangerPatrolMonth = -999;
    public int lastHotSpringMonth = -999;
    public int lastMapleTapMonth = -999;
    public int lastCheeseMakerMonth = -999;
    public int hotSpringSpasOpened = 0;
    public int cheeseWheelsCured = 0;

    // Round 125 — interactive minigame cooldowns/state
    public int lastHorseBreedingMonth = -999;
    public int lastEclipseWatchMonth = -999;
    public int lastStorytellerMonth = -999;
    public int lastPigeonLoftMonth = -999;
    public int lastChaiVendorMonth = -999;
    public int lastBookbinderMonth = -999;
    public int champPigeonsBred = 0;
    public int booksBound = 0;

    // Round 126 — interactive minigame cooldowns/state
    public int lastCarriageRestoreMonth = -999;
    public int lastMusicBoxMonth = -999;
    public int lastSnorkelTourMonth = -999;
    public int lastSpiceGardenMonth = -999;
    public int lastSnowmanFestMonth = -999;
    public int lastCartographerMonth = -999;
    public int carriagesRestored = 0;
    public int cartographerMaps = 0;

    // Round 127 — interactive minigame cooldowns/state
    public int lastSpeedSkateMonth = -999;
    public int lastVinylShopMonth = -999;
    public int lastPumpkinCarveMonth = -999;
    public int lastWatchSmithMonth = -999;
    public int lastToyWorkshopMonth = -999;
    public int lastBobaTeaMonth = -999;
    public int vinylAlbumsSold = 0;
    public int toysCrafted = 0;

    // Round 128 — interactive minigame cooldowns/state
    public int lastAppleCiderMonth = -999;
    public int lastBirdCallingMonth = -999;
    public int lastHandPiesMonth = -999;
    public int lastLockKeyMonth = -999;
    public int lastRibbonDanceMonth = -999;
    public int lastSpotlightOpMonth = -999;
    public int ciderGallonsSold = 0;
    public int spotlightShowsRun = 0;

    // Round 129 — interactive minigame cooldowns/state
    public int lastMarineBiologyMonth = -999;
    public int lastQuiltBeeMonth = -999;
    public int lastDogShowMonth = -999;
    public int lastBowMakerMonth = -999;
    public int lastStampDesignerMonth = -999;
    public int lastPhotoStudioMonth = -999;
    public int marineSpecimens = 0;
    public int stampSeriesIssued = 0;

    // Round 130 — interactive minigame cooldowns/state
    public int lastLacrosseMonth = -999;
    public int lastAquaponicsMonth = -999;
    public int lastSubTourMonth = -999;
    public int lastSolarCookerMonth = -999;
    public int lastBlossomFestMonth = -999;
    public int lastBanjoPlayerMonth = -999;
    public int aquaponicsHarvests = 0;
    public int blossomFestivals = 0;

    // Round 131 — interactive minigame cooldowns/state
    public int lastTrapezeMonth = -999;
    public int lastHedgeMazeMonth = -999;
    public int lastBeachCleanupMonth = -999;
    public int lastCostumeShopMonth = -999;
    public int lastDonutShopMonth = -999;
    public int lastLifeguardMonth = -999;
    public int hedgeMazesDesigned = 0;
    public int donutBoxesSold = 0;

    // Round 132 — interactive minigame cooldowns/state
    public int lastSnowGlobeMonth = -999;
    public int lastStableHandMonth = -999;
    public int lastPhoMasterMonth = -999;
    public int lastSeaStarMonth = -999;
    public int lastSourdoughMonth = -999;
    public int lastPizzaMakerMonth = -999;
    public int snowGlobesPainted = 0;
    public int pizzasServed = 0;

    // Round 133 — interactive minigame cooldowns/state
    public int lastHurdyGurdyMonth = -999;
    public int lastConciergeMonth = -999;
    public int lastWildlifeCensusMonth = -999;
    public int lastWallpaperMonth = -999;
    public int lastEtiquetteMonth = -999;
    public int lastBagelSliceMonth = -999;
    public int conciergeRequestsHandled = 0;
    public int wallpaperRolls = 0;

    // Round 134 — interactive minigame cooldowns/state
    public int lastWaxCylinderMonth = -999;
    public int lastCrystalCaveMonth = -999;
    public int lastEmpanadaMonth = -999;
    public int lastTelescopeWorkshopMonth = -999;
    public int lastCabDriverMonth = -999;
    public int lastTugboatMonth = -999;
    public int waxRecordings = 0;
    public int telescopesAssembled = 0;

    // Round 135 — interactive minigame cooldowns/state
    public int lastCroissantMonth = -999;
    public int lastTarotMonth = -999;
    public int lastMarionetteMonth = -999;
    public int lastRotiChefMonth = -999;
    public int lastWindowWasherMonth = -999;
    public int lastFountainBuilderMonth = -999;
    public int croissantsSold = 0;
    public int fountainsBuilt = 0;

    // Round 136 — interactive minigame cooldowns/state
    public int lastConductorTestMonth = -999;
    public int lastTatamiMonth = -999;
    public int lastTagineMonth = -999;
    public int lastBeachcomberMonth = -999;
    public int lastRamenBarMonth = -999;
    public int lastGelatoStandMonth = -999;
    public int tatamiMatsLaid = 0;
    public int ramenBowlsServed = 0;

    // Round 137 — interactive minigame cooldowns/state
    public int lastLemonadeMonth = -999;
    public int lastHammerThrowMonth = -999;
    public int lastMacaronMonth = -999;
    public int lastGemCutterMonth = -999;
    public int lastEggSpoonMonth = -999;
    public int lastPloughMatchMonth = -999;
    public int lemonadeStallsRun = 0;
    public int gemsCut = 0;

    // Round 138 — interactive minigame cooldowns/state
    public int lastCobblerMonth = -999;
    public int lastFalafelMonth = -999;
    public int lastTomatoHouseMonth = -999;
    public int lastHandLoomMonth = -999;
    public int lastVinylMasterMonth = -999;
    public int lastParkDesignMonth = -999;
    public int rugsWoven = 0;
    public int parksDesigned = 0;

    // Round 139 — interactive minigame cooldowns/state
    public int lastPieFestivalMonth = -999;
    public int lastBicycleRestoreMonth = -999;
    public int lastMangoFestivalMonth = -999;
    public int lastMarigoldMonth = -999;
    public int lastTeaHouseMonth = -999;
    public int lastMovieNightMonth = -999;
    public int piesBaked = 0;
    public int teaHousesOpened = 0;

    // Round 140 — interactive minigame cooldowns/state
    public int lastSandalwoodMonth = -999;
    public int lastCoconutStandMonth = -999;
    public int lastBanyanMonth = -999;
    public int lastSaffronMonth = -999;
    public int lastOliveOilMonth = -999;
    public int lastTopiaryMonth = -999;
    public int sandalwoodFigures = 0;
    public int topiariesShaped = 0;

    // Round 141 — interactive minigame cooldowns/state
    public int lastSariWeaverMonth = -999;
    public int lastVegCarvingMonth = -999;
    public int lastSugarCaneMonth = -999;
    public int lastBlockPrintMonth = -999;
    public int lastRangoliMonth = -999;
    public int lastBambooFluteMonth = -999;
    public int sarisWoven = 0;
    public int bambooFlutesCarved = 0;

    // Round 142 — interactive minigame cooldowns/state
    public int lastSaltPanMonth = -999;
    public int lastPigmentMixerMonth = -999;
    public int lastCoffeePlantMonth = -999;
    public int lastSoapMakerMonth = -999;
    public int lastBananaLeafMonth = -999;
    public int lastHennaMonth = -999;
    public int soapBarsMade = 0;
    public int hennaArtists = 0;

    // Round 143 — interactive minigame cooldowns/state
    public int lastCottonSpinMonth = -999;
    public int lastTofuMakerMonth = -999;
    public int lastMangoPickleMonth = -999;
    public int lastMochiMakerMonth = -999;
    public int lastGlassBangleMonth = -999;
    public int lastTinLanternMonth = -999;
    public int cottonSpunBales = 0;
    public int tinLanternsForged = 0;

    // Round 144 — interactive minigame cooldowns/state
    public int lastWagonWheelMonth = -999;
    public int lastToyBoatMonth = -999;
    public int lastKiteWorkshopMonth = -999;
    public int lastCardamomMonth = -999;
    public int lastMosaicTileMonth = -999;
    public int lastPomegranateMonth = -999;
    public int wagonWheelsForged = 0;
    public int mosaicPanelsLaid = 0;

    // Round 145 — interactive minigame cooldowns/state
    public int lastJasmineGarlandMonth = -999;
    public int lastTablaMakerMonth = -999;
    public int lastCandleDipMonth = -999;
    public int lastAlmondConfMonth = -999;
    public int lastWalnutCrackMonth = -999;
    public int lastCarromMonth = -999;
    public int jasmineGarlandsSold = 0;
    public int carromTitles = 0;

    // Round 146 — interactive minigame cooldowns/state
    public int lastToyTrainMonth = -999;
    public int lastGarlicPlaitMonth = -999;
    public int lastToyBowMonth = -999;
    public int lastBhajiStandMonth = -999;
    public int lastCompassMakerMonth = -999;
    public int lastIdliStandMonth = -999;
    public int toyTrainsCarved = 0;
    public int idliServingsSold = 0;

    // Round 147 — interactive minigame cooldowns/state
    public int lastPickleJarMonth = -999;
    public int lastPatangKiteMonth = -999;
    public int lastBhuttaRoastMonth = -999;
    public int lastDiyaPainterMonth = -999;
    public int lastAamrasPressMonth = -999;
    public int lastKhadiSpinMonth = -999;
    public int pickleJarsSealed = 0;
    public int diyasPainted = 0;

    // Round 148 — interactive minigame cooldowns/state
    public int lastSunflowerMonth = -999;
    public int lastChaiCartMonth = -999;
    public int lastBonsaiTrimMonth = -999;
    public int lastChestnutRoastMonth = -999;
    public int lastSaladBarMonth = -999;
    public int lastTablaTuneMonth = -999;
    public int sunflowerSeedsHarvested = 0;
    public int chaiCupsPoured = 0;

    // Round 149 — interactive minigame cooldowns/state
    public int lastHoneyHiveMonth = -999;
    public int lastMintFarmMonth = -999;
    public int lastPretzelMonth = -999;
    public int lastVineyardMonth = -999;
    public int lastCactusNurseryMonth = -999;
    public int lastTeapotPaintMonth = -999;
    public int honeyJarsSpun = 0;
    public int pretzelsTwisted = 0;

    // Round 150 — interactive minigame cooldowns/state
    public int lastTrafficSignalMonth = -999;
    public int lastVolcanoWatchMonth = -999;
    public int lastMuseumCuratorMonth = -999;
    public int lastFountainRestoreMonth = -999;
    public int lastFerrisWheelMonth = -999;
    public int lastPlanetariumMonth = -999;
    public int trafficSignalsTuned = 0;
    public int planetariumShowsRun = 0;

    // Round 151 — interactive minigame cooldowns/state
    public int lastMetroDispatchMonth = -999;
    public int lastFireBrigadeMonth = -999;
    public int lastWeatherBalloonMonth = -999;
    public int lastCraneOpMonth = -999;
    public int lastBikeShareMonth = -999;
    public int metroTrainsDispatched = 0;
    public int mapsDrawn = 0;

    public int lastMountainRescueMonth = -999;
    public int lastAuroraForecastMonth = -999;
    public int lastCanalLockMonth = -999;
    public int lastRadioStationMonth = -999;
    public int lastZooKeeperMonth = -999;
    public int radioBroadcasts = 0;

    // Round 153 — interactive minigame cooldowns/state
    public int lastTsunamiSirenMonth = -999;
    public int lastCathedralMonth = -999;
    public int lastAirAmbulanceMonth = -999;
    public int lastTractorMechMonth = -999;
    public int sirenDrillsPassed = 0;
    public int stainedPanelsFinished = 0;

    public int lastMonsoonDrainMonth = -999;
    public int lastSnowPlowMonth = -999;
    public int lastWindowGlazeMonth = -999;
    public int lastOpenMicMonth = -999;
    public int lastPaleoDigMonth = -999;
    public int rideInspections = 0;
    public int fossilsRecovered = 0;

    // Round 155 — interactive minigame cooldowns/state
    public int lastHarborPilotMonth = -999;
    public int lastPollinatorMonth = -999;
    public int lastStationMasterMonth = -999;
    public int lastClimbingWallMonth = -999;
    public int lastHeritageWallMonth = -999;
    public int lastTailorShopMonth = -999;
    public int shipsPiloted = 0;
    public int garmentsStitched = 0;

    // Round 156 — interactive minigame cooldowns/state
    public int lastCometWatchMonth = -999;
    public int lastCarouselMonth = -999;
    public int lastTurtleHatcheryMonth = -999;
    public int cometsImaged = 0;
    public int hatchlingsReleased = 0;

    public int lastForensicsMonth = -999;
    public int lastAutoRickshawMonth = -999;
    public int lastBirdRescueMonth = -999;
    public int lastRefugeeCampMonth = -999;
    public int lastTempleRestoreMonth = -999;
    public int skydivesLogged = 0;
    public int birdsReleased = 0;

    public int lastRiverboatMonth = -999;
    public int lastArchiveVaultMonth = -999;
    public int lastTireShopMonth = -999;
    public int lastStormChaserMonth = -999;
    public int lastWindTunnelMonth = -999;
    public int mirrorPanelsHung = 0;
    public int wtRunsLogged = 0;

    // Round 159 — interactive minigame cooldowns/state
    public int lastDentalCampMonth = -999;
    public int lastRecyclingMonth = -999;
    public int lastPotholeMonth = -999;
    public int lastOpticianMonth = -999;
    public int lastFilmSetMonth = -999;
    public int teethTreated = 0;
    public int filmTakesShot = 0;

    // Round 160 — interactive minigame cooldowns/state
    public int lastMountedPoliceMonth = -999;
    public int lastGreenhouseMonth = -999;
    public int lastVeteransHallMonth = -999;
    public int lastTbmMonth = -999;
    public int lastPollingMonth = -999;
    public int patrolsCompleted = 0;
    public int ballotsCast = 0;

    // Round 161 — interactive minigame cooldowns/state
    public int lastAirTankerMonth = -999;
    public int lastSafetyAuditMonth = -999;
    public int lastTaxiMedallionMonth = -999;
    public int lastRepairCafeMonth = -999;
    public int lastTramMaintMonth = -999;
    public int dropsCompleted = 0;
    public int itemsRepaired = 0;

    // Round 162 — interactive minigame cooldowns/state
    public int lastCoastGuardMonth = -999;
    public int lastPharmacyMonth = -999;
    public int lastDrawbridgeMonth = -999;
    public int lastKnotSchoolMonth = -999;
    public int lastSkylightMonth = -999;
    public int cuttersDeployed = 0;
    public int prescriptionsFilled = 0;

    // Round 163 — interactive minigame cooldowns/state
    public int lastRadioTelescopeMonth = -999;
    public int lastStreetlightMonth = -999;
    public int lastGlassblowerMonth = -999;
    public int lastGarbageRouteMonth = -999;
    public int lastBikeRaceMonth = -999;
    public int radioScansLogged = 0;
    public int binsCollected = 0;

    // Round 164 — interactive minigame cooldowns/state
    public int lastAirShowMonth = -999;
    public int lastMriClinicMonth = -999;
    public int lastFerryTerminalMonth = -999;
    public int lastAntiqueMonth = -999;
    public int lastQuiltingMonth = -999;
    public int lastAvalancheMonth = -999;
    public int airShowFlights = 0;
    public int quiltsFinished = 0;

    public int lastSolarArrayMonth = -999;
    public int lastTollPlazaMonth = -999;
    public int lastMosaicMonth = -999;
    public int lastCurtainWallMonth = -999;
    public int lastDroneShowMonth = -999;
    public int symphonyEncores = 0;
    public int droneFormationsRun = 0;

    public boolean gameOver;
    public String gameOverReason;

    public GameState() {}

    public int year() { return 2026 + month / 12; }
    public int monthOfYear() { return (month % 12) + 1; }

    public CountryState player() {
        return countries.get(playerCountryId);
    }
}
