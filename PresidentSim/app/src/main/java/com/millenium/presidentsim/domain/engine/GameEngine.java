package com.millenium.presidentsim.domain.engine;

import com.millenium.presidentsim.domain.model.Achievement;
import com.millenium.presidentsim.domain.model.AchievementId;
import com.millenium.presidentsim.domain.model.AdvisorType;
import com.millenium.presidentsim.domain.model.Amendment;
import com.millenium.presidentsim.domain.model.AnthemTheme;
import com.millenium.presidentsim.domain.model.Commodity;
import com.millenium.presidentsim.domain.model.CreditRating;
import com.millenium.presidentsim.domain.model.CyberOp;
import com.millenium.presidentsim.domain.model.FactionApproval;
import com.millenium.presidentsim.domain.model.LegacyProject;
import com.millenium.presidentsim.domain.model.PoliticalParty;
import com.millenium.presidentsim.domain.model.TradeBloc;
import com.millenium.presidentsim.domain.model.Weather;
import com.millenium.presidentsim.domain.model.HolidayType;
import com.millenium.presidentsim.domain.model.IntelReport;
import com.millenium.presidentsim.domain.model.MilitaryBranches;
import com.millenium.presidentsim.domain.model.OpinionPoll;
import com.millenium.presidentsim.domain.model.ProxyWar;
import com.millenium.presidentsim.domain.model.RefugeeCamp;
import com.millenium.presidentsim.domain.model.SovereignFund;
import com.millenium.presidentsim.domain.model.TariffLevel;
import com.millenium.presidentsim.domain.model.Difficulty;
import com.millenium.presidentsim.domain.model.HostedWorldEvent;
import com.millenium.presidentsim.domain.model.Ideology;
import com.millenium.presidentsim.domain.model.NaturalDeposit;
import com.millenium.presidentsim.domain.model.Rebellion;
import com.millenium.presidentsim.domain.model.SpaceMilestone;
import com.millenium.presidentsim.domain.model.SpaceProgress;
import com.millenium.presidentsim.domain.model.WorldEventType;
import com.millenium.presidentsim.domain.model.Building;
import com.millenium.presidentsim.domain.model.BuildOrder;
import com.millenium.presidentsim.domain.model.BuildingType;
import com.millenium.presidentsim.domain.model.Country;
import com.millenium.presidentsim.domain.model.CountryState;
import com.millenium.presidentsim.domain.model.Election;
import com.millenium.presidentsim.domain.model.EventChoice;
import com.millenium.presidentsim.domain.model.EventKind;
import com.millenium.presidentsim.domain.model.GameEvent;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.domain.model.Loan;
import com.millenium.presidentsim.domain.model.NewsItem;
import com.millenium.presidentsim.domain.model.ResearchProgress;
import com.millenium.presidentsim.domain.model.Sanction;
import com.millenium.presidentsim.domain.model.Summit;
import com.millenium.presidentsim.domain.model.SummitTopic;
import com.millenium.presidentsim.domain.model.TechNode;
import com.millenium.presidentsim.domain.model.Treaty;
import com.millenium.presidentsim.domain.model.TreatyType;
import com.millenium.presidentsim.domain.model.War;
import com.millenium.presidentsim.domain.model.PopulationPolicy;
import com.millenium.presidentsim.domain.model.StateReligion;
import com.millenium.presidentsim.domain.model.NationalBrand;
import com.millenium.presidentsim.domain.model.NationalServiceType;
import com.millenium.presidentsim.domain.model.SuccessorType;
import com.millenium.presidentsim.domain.model.ConstitutionalReform;
import com.millenium.presidentsim.domain.model.ImmigrationPolicy;

import java.util.EnumSet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Stateless engine. Every method takes a GameState and mutates it in place, returning the
 * same instance for convenience. Mutating in place keeps the Java code straightforward — there
 * is exactly one live GameState held by the ViewModel.
 */
public final class GameEngine {
    private GameEngine() {}

    private static final long STARTING_TREASURY = 50_000_000L;
    private static final int MAX_NEWS = 50;
    private static final int MAX_GAME_MONTHS = 12 * 20;  // 20 years in office
    private static final int ELECTION_INTERVAL_MONTHS = 48;
    private static final int MAX_ADVISORS = 3;
    private static final int COUP_APPROVAL_THRESHOLD = 20;
    private static final int COUP_MONTHS_TOLERATED = 6;
    private static final int WORLD_EVENT_COOLDOWN_MONTHS = 60;
    private static final long LOAN_TRANCHE = 10_000_000L;
    private static final int LOAN_TERM_MONTHS = 60;
    private static final int LOAN_RATE_BPS = 500;        // 5.00 % annual
    private static final long SANCTION_TARGET_GDP_DRAIN = 250_000L;
    private static final long SANCTION_SELF_GDP_DRAIN = 80_000L;

    // ===== Game lifecycle =====

    public static GameState newGame(String playerCountryId, List<Country> all) {
        return newGame(playerCountryId, all, Difficulty.NORMAL, Ideology.DEMOCRACY, System.currentTimeMillis());
    }

    public static GameState newGame(String playerCountryId, List<Country> all, Difficulty diff) {
        return newGame(playerCountryId, all, diff, Ideology.DEMOCRACY, System.currentTimeMillis());
    }

    public static GameState newGame(String playerCountryId, List<Country> all, Difficulty diff, Ideology ideo) {
        return newGame(playerCountryId, all, diff, ideo, System.currentTimeMillis());
    }

    public static GameState newGame(String playerCountryId, List<Country> all,
                                    Difficulty diff, Ideology ideo, long seed) {
        Random rng = new Random(seed);
        GameState s = new GameState();
        s.saveId = "save-" + System.currentTimeMillis();
        s.month = 0;
        s.playerCountryId = playerCountryId;
        s.difficulty = diff;
        s.ideology = ideo;
        long treasury = diff.startingTreasury;
        for (Country c : all) {
            s.countries.put(c.id, new CountryState(c, treasury));
        }
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                int base = rng.nextInt(61) - 30;
                if (all.get(i).id.equals(playerCountryId) || all.get(j).id.equals(playerCountryId)) {
                    base += ideo.aiRelationBaseShift;
                }
                s.relations.set(all.get(i).id, all.get(j).id, base);
            }
        }
        s.playerPopulation = s.player().country.population;
        s.parties.add(new PoliticalParty("Nationalists", 25));
        s.parties.add(new PoliticalParty("Progressives", 25));
        s.parties.add(new PoliticalParty("Greens", 20));
        s.news.add(new NewsItem(0, "President of " + s.player().country.name + " sworn in."));
        return s;
    }

    public static GameState advanceTurn(GameState s) {
        if (s.gameOver) return s;
        Random rng = new Random(s.month * 1_000_003L ^ System.nanoTime());
        s.month += 1;
        tickEconomies(s);
        completeBuilds(s);
        completeResearch(s);
        aiCountryDecisions(s, rng);
        tickWars(s, rng);
        tickSanctions(s);
        tickLoans(s);
        tickAdvisors(s);
        tickPollution(s, rng);
        tickTradeRoutes(s);
        tickMarket(s, rng);
        tickNukeCount(s);
        tickPopulation(s);
        tickInflation(s);
        tickCorruption(s, rng);
        tickConscription(s);
        tickSpaceRace(s);
        tickTourism(s);
        tickEducation(s);
        tickHealthcare(s);
        tickRebellion(s, rng);
        tickUNSeat(s);
        tickMultiEmbargo(s);
        tickDiaspora(s);
        tickBlackMarket(s, rng);
        tickMediaEmpire(s);
        tickMilitaryBranches(s);
        tickCommodityPrices(s, rng);
        tickCommodityProduction(s);
        tickAirlineRoutes(s);
        tickSeasonalGdp(s);
        tickFactions(s);
        expireIntelReports(s);
        tickCulturalInfluence(s);
        tickRefugeeCamps(s);
        tickAnthemBonus(s);
        tickWeather(s, rng);
        tickParties(s, rng);
        tickTradeBloc(s);
        tickInfraDecay(s, rng);
        tickLegacyProject(s);
        tickDiplomaticImmunity(s);
        tickProxyWars(s, rng);
        tickSovereignFund(s);
        tickPropagandaRadio(s);
        tickMigration(s);
        tickPolls(s);
        tickEmergencyPowers(s);
        tickTariffs(s);
        tickSurveillance(s);
        tickEnergyIndex(s);
        tickEmbassies(s);
        tickParadeDeterrent(s);
        tickFoodSecurity(s);
        tickPeacePrize(s);
        tickPiracy(s, rng);
        tickThinkTanks(s, rng);
        tickMarriageDefense(s);
        tickDoomsdayClock(s);
        tickMuseum(s, rng);
        tickBlackOps(s, rng);
        tickBrainGain(s);
        tickTradeCaravans(s);
        tickCensus(s, rng);
        tickFIA(s, rng);
        tickDebtCeiling(s);
        tickClimateAccords(s);
        maybeStateFuneral(s, rng);
        tickUndergroundEconomy(s);
        tickLottery(s);
        tickTourismCampaign(s);
        tickWaterCrisis(s, rng);
        tickNationalGuard(s);
        tickMediaCensorship(s);
        tickNationalAirline(s);
        tickArmsLimitation(s);
        tickPopulationPolicy(s);
        tickHeritageSites(s);
        tickAsylumIntel(s, rng);
        tickTransit(s);
        tickStateReligion(s);
        tickForeignStudents(s);
        tickBorderWall(s);
        tickSportsLeague(s);
        tickArchives(s);
        tickIntelAlliance(s, rng);
        tickCurrencyPeg(s);
        tickEnvoys(s);
        tickNationalBrand(s);
        tickWhistleblower(s, rng);
        tickForeignBase(s);
        tickPensionFund(s);
        tickSpaceTourism(s);
        tickDigitalCurrency(s);
        tickFreeTradeZone(s);
        tickNationalService(s);
        tickOffshoreBanking(s);
        tickEnergyExport(s);
        tickHealthInsurance(s);
        tickFilmStudio(s);
        tickFederalReserve(s);
        tickAgriSubsidy(s);
        tickCyberEspionageRing(s, rng);
        tickMonument(s);
        tickSanctionCoalition(s);
        tickWarBonds(s);
        tickPublicHousing(s);
        tickMercenaries(s);
        maybeLotteryJackpot(s, rng);
        tickVeteransAffairs(s);
        tickTechExportBans(s);
        tickSuccessor(s);
        tickMaintenanceFund(s);
        tickDiplomaticBoycotts(s);
        tickCyberInsurance(s);
        tickNationalFirewall(s);
        tickGoldStandard(s);
        tickAidAgency(s);
        tickStimulus(s);
        tickMartialLaw(s);
        tickAsteroidMining(s);
        tickNationalId(s);
        tickFdi(s);
        tickPresidentialLibrary(s);
        tickConvention(s);
        tickArmsFactory(s);
        tickDoomsdayVault(s);
        tickCryptoMining(s);
        tickRetirementFund(s);
        tickWorldGovernment(s);
        tickEconomicUnion(s);
        maybeAlienSignal(s, rng);
        tickSpaceColony(s);
        tickGlobalHealth(s);
        maybeCorruptionInvestigation(s);
        maybeRoyalHeir(s, rng);
        tickTerraform(s);
        tickDoubleAgents(s, rng);
        maybeClimateCatastrophe(s);
        tickTradeWars(s);
        tickCitizenProtection(s);
        tickPropagandaBlitz(s);
        maybePopulationBoom(s, rng);
        tickEconEspionage(s);
        tickBankruptcyProtection(s);
        tickSecretTreaty(s, rng);
        tickRecession(s);
        tickAiLab(s);
        tickPeaceWindows(s);
        tickDebtInterest(s);
        tickWarExhaustion(s);
        tickGoldenAge(s);
        tickCoalition(s);
        tickStrategicReserve(s);
        tickBlockades(s);
        tickSciencePrize(s, rng);
        tickDiasporaBonds(s);
        tickBudgetPlan(s);
        tickApprovalHistory(s);
        tickForecastBet(s);
        tickTaxPolicy(s);
        tickHappiness(s);
        tickDemographics(s);
        tickTransport(s);
        tickStrategicReserve(s);
        tickUnemployment(s);
        tickRuleOfLaw(s);
        tickImmigration(s);
        tickPublicWages(s, rng);
        tickHousing(s);
        tickTourism(s);
        tickStockMarket(s, rng);
        tickCyber(s, rng);
        tickOutbreak(s, rng);
        tickNationalPride(s);
        tickBiodiversity(s);
        tickRecidivism(s);
        tickMentalHealth(s);
        tickGenderEquality(s);
        tickAddiction(s);
        tickStartups(s);
        tickAutomation(s);
        tickOrganDonor(s);
        tickBroadband(s);
        tickRenewables(s);
        tickReputation(s);
        tickUniversities(s);
        tickPorts(s);
        tickSovereignWealth(s);
        tickFilmIndustry(s);
        tickPatents(s);
        tickCrime(s);
        tickCentralBank(s);
        tickRuralDev(s);
        tickUrbanPlanning(s);
        tickSatellites(s);
        tickPressFreedom(s);
        tickJudiciary(s);
        tickForestCover(s);
        tickBiotech(s);
        tickCurrencyStrength(s);
        tickIndustrialBase(s);
        tickFertility(s);
        tickHospitals(s);
        tickBigTech(s);
        tickInclusion(s);
        tickFisheries(s);
        tickNuclear(s, rng);
        tickInequality(s);
        tickLandReform(s);
        tickLifestyle(s);
        tickFinancialInclusion(s);
        tickReligiousHarmony(s);
        tickArtsScene(s);
        tickRailNetwork(s);
        tickSez(s);
        tickCarbonTax(s);
        tickSkilledMigration(s);
        tickAnticorruptionAgency(s);
        tickElectoralIntegrity(s);
        maybeLobbyingOffer(s, rng);
        maybeRedPhoneCrisis(s, rng);
        s.liveProjectedLegacy = computeLegacy(s);
        maybeDiplomaticImmunityScandal(s, rng);
        maybeDiplomaticIncident(s, rng);
        maybeAssassinationPlot(s, rng);
        maybeWarCrimesAgainstPlayer(s, rng);
        maybeSecretSociety(s, rng);
        tickCreditRating(s);
        tickCivilLiberties(s);
        tickNaturalDeposits(s);
        maybeDiscoverResource(s, rng);
        maybeRunElection(s);
        maybeSpawnEvent(s, rng);
        tickCoupRisk(s);
        if (s.month % 12 == 0) s.propagandaPushesThisYear = 0;
        checkAchievements(s);
        checkLossConditions(s);
        return s;
    }

    // ===== Per-turn systems =====

    private static void tickEconomies(GameState s) {
        for (CountryState cs : s.countries.values()) {
            long buildingGdp = 0, buildingUpkeep = 0;
            for (Building b : cs.buildings) {
                if (b.active) {
                    buildingGdp += b.type.gdpBoost;
                    buildingUpkeep += b.type.upkeep;
                }
            }
            long baseTax = cs.gdp / 120;                          // ~10% annual, monthly
            // Larger population = slightly more tax; pop-growth bonus (player only)
            if (cs.country.id.equals(s.playerCountryId) && s.playerPopulation > cs.country.population) {
                long popGrowthFactor = (s.playerPopulation - cs.country.population) / 10_000_000L;
                baseTax += popGrowthFactor * 10_000;
            }
            // Inflation erodes income (player only)
            if (cs.country.id.equals(s.playerCountryId) && s.inflation > 0) {
                baseTax -= baseTax * s.inflation / 200;  // 50% of inflation rate penalizes tax
            }
            // High interest rate slows GDP growth (applied below)
            long warDrain = countWarsInvolving(s, cs.country.id) * 300_000L;
            // Finance Minister: +10% tax, -10% upkeep (player only)
            if (cs.country.id.equals(s.playerCountryId) && s.advisors.contains(AdvisorType.FINANCE)) {
                baseTax += baseTax / 10;
                buildingUpkeep -= buildingUpkeep / 10;
            }
            // Ideology: Socialism boosts civic GDP, taxes -10%
            if (cs.country.id.equals(s.playerCountryId) && s.ideology == Ideology.SOCIALISM) {
                long civicBonus = 0;
                for (Building b : cs.buildings) {
                    if (b.active && (b.type == BuildingType.HOSPITAL
                            || b.type == BuildingType.GARDEN
                            || b.type == BuildingType.UNIVERSITY)) {
                        civicBonus += b.type.gdpBoost / 4;
                    }
                }
                buildingGdp += civicBonus;
                baseTax -= baseTax / 10;
            }
            cs.treasury += baseTax - buildingUpkeep - warDrain;
            long gdpGrowth = (cs.gdp / 240) + buildingGdp / 12;
            // Interest rate policy dampens GDP growth (player)
            if (cs.country.id.equals(s.playerCountryId) && s.interestRatePolicy == 2) {
                gdpGrowth = gdpGrowth * 70 / 100;
            }
            // Corruption leaks treasury
            if (cs.country.id.equals(s.playerCountryId) && s.corruption > 0) {
                cs.treasury -= (long) s.corruption * 15_000L;
            }
            cs.gdp += gdpGrowth;
            if (cs.treasury < 0) {
                cs.approval = Math.max(0, cs.approval - 3);
            } else if (cs.approval < 50) {
                int bonus = cs.country.id.equals(s.playerCountryId) ? s.ideology.approvalDriftBoostAtLow : 0;
                cs.approval = Math.min(100, cs.approval + 1 + bonus);
            }
        }
    }

    private static int countWarsInvolving(GameState s, String countryId) {
        if (countryId.equals(s.playerCountryId)) return s.wars.size();
        int n = 0;
        for (War w : s.wars) if (w.opponentId.equals(countryId)) n++;
        return n;
    }

    private static void completeBuilds(GameState s) {
        int playerFinished = 0;
        for (CountryState cs : s.countries.values()) {
            Iterator<BuildOrder> it = cs.buildQueue.iterator();
            while (it.hasNext()) {
                BuildOrder bo = it.next();
                if (bo.finishOnMonth <= s.month) {
                    cs.buildings.add(new Building(bo.type, s.month));
                    cs.approval = clamp(cs.approval + bo.type.approvalDelta, 0, 100);
                    cs.military += bo.type.militaryBoost;
                    it.remove();
                    if (cs.country.id.equals(s.playerCountryId)) playerFinished++;
                }
            }
        }
        if (playerFinished > 0) {
            addNews(s, playerFinished + " construction project(s) completed.");
        }
    }

    private static void completeResearch(GameState s) {
        for (CountryState cs : s.countries.values()) {
            Iterator<ResearchProgress> it = cs.researchQueue.iterator();
            while (it.hasNext()) {
                ResearchProgress rp = it.next();
                if (rp.finishOnMonth <= s.month) {
                    cs.researched.add(rp.techId);
                    it.remove();
                    if (cs.country.id.equals(s.playerCountryId)) {
                        addNews(s, "Research complete: " + rp.techId);
                    }
                }
            }
        }
    }

    private static void aiCountryDecisions(GameState s, Random rng) {
        List<String> ids = new ArrayList<>(s.countries.keySet());
        for (String id : ids) {
            if (id.equals(s.playerCountryId)) continue;
            CountryState cs = s.countries.get(id);
            if (cs == null) continue;

            // Build something occasionally
            if (cs.treasury > 5_000_000 && cs.buildQueue.size() < 2 && rng.nextInt(100) < 30) {
                BuildingType[] types = BuildingType.values();
                BuildingType pick = types[rng.nextInt(types.length)];
                if (cs.treasury >= pick.cost) {
                    cs.treasury -= pick.cost;
                    cs.buildQueue.add(new BuildOrder(pick, s.month + pick.buildMonths));
                }
            }

            // Friendly nation occasionally proposes a trade pact as an event
            int rel = s.relations.get(id, s.playerCountryId);
            if (rng.nextInt(100) < 4 && rel > 30 && !hasTreaty(s, id, TreatyType.TRADE)) {
                GameEvent ev = new GameEvent();
                ev.id = "pact-" + s.month + "-" + id;
                ev.kind = EventKind.PACT_PROPOSAL;
                ev.title = cs.country.flagEmoji + " " + cs.country.name + " proposes a Trade Agreement";
                ev.body = cs.country.name + " extends a hand. Accepting boosts GDP and relations; declining costs a little goodwill.";
                ev.choices.add(new EventChoice("Accept").treasury(-200_000).approval(1));
                ev.choices.add(new EventChoice("Decline").approval(-1));
                ev.month = s.month;
                s.pendingEvents.add(ev);
            }

            // Hostile AI may cyber-attack player (reduced by cyber defense)
            if (rel < -40 && rng.nextInt(100) < 5) {
                int blocked = s.cyberDefenseLevel * 25 + (s.nationalFirewallActive ? 20 : 0);
                if (rng.nextInt(100) >= blocked) {
                    long damage = 1_000_000L;
                    if (s.cyberInsuranceActive) {
                        long covered = damage * 80 / 100;
                        s.player().treasury -= (damage - covered);
                        addNews(s, cs.country.name + " cyber attack! Insurance covered 80%. -$" + ((damage - covered) / 1000) + "K.");
                    } else {
                        s.player().treasury -= damage;
                        addNews(s, cs.country.name + " launched cyber attack! -$1M treasury.");
                    }
                } else {
                    addNews(s, "Cyber Defense Grid blocked attack from " + cs.country.name + "!");
                    if (s.cyberDefenseLevel >= 2) {
                        s.intelReports.add(new IntelReport(id, s.month,
                                "Counter-intel from blocked cyber: " + cs.country.name + " mil=" + cs.military));
                    }
                }
            }

            // Hostile AI may declare war if much stronger and relations terrible
            int playerMil = s.player().military;
            int warRoll = s.difficulty.aiWarRollPct;
            if (s.nukes > 0) warRoll /= 2;   // nuclear deterrent
            if (s.month - s.lastParadeMonth < 6) warRoll /= 2;  // parade deterrent
            if (s.month < s.hotlineProtectionEndMonth) warRoll = 0; // crisis hotline blocks
            if (rel < -60 && cs.military > playerMil * 1.4 && !atWarWith(s, id)
                    && rng.nextInt(100) < warRoll) {
                // UN Security Council veto — blocks one war every 24 months
                if (s.hasUNSeat && (s.month - s.lastVetoMonth >= 24)) {
                    s.lastVetoMonth = s.month;
                    addNews(s, "UN veto blocked " + cs.country.name + "'s war declaration!");
                } else {
                    s.wars.add(new War(id, s.month));
                    addNews(s, cs.country.flagEmoji + " " + cs.country.name + " has declared war!");
                    if (s.secretAllyId != null && !s.secretAllyId.equals(id)) {
                        CountryState ally = s.countries.get(s.secretAllyId);
                        if (ally != null) {
                            cs.military = Math.max(0, cs.military - ally.military / 4);
                            addNews(s, "Secret ally " + ally.country.name + " strikes from the shadows! Enemy military weakened.");
                        }
                    }
                }
            }
        }
    }

    private static void tickWars(GameState s, Random rng) {
        if (s.wars.isEmpty()) return;
        Iterator<War> it = s.wars.iterator();
        List<War> resolved = new ArrayList<>();
        while (it.hasNext()) {
            War w = it.next();
            CountryState opp = s.countries.get(w.opponentId);
            CountryState player = s.player();
            if (opp == null) continue;
            // Branch-weighted combat power (navy matters more vs island nations)
            MilitaryBranches b = s.branches;
            int branchPower = b.army + b.navy + b.airForce;
            int playerPower = Math.max(player.military, branchPower) + rng.nextInt(100);
            int oppPower = opp.military + rng.nextInt(100);
            int delta = clamp((playerPower - oppPower) / 20, -15, 15);
            w.playerWarScore += delta;
            w.battlesFought += 1;
            addNews(s, "Skirmish with " + opp.country.name + ": " + (delta >= 0 ? "+" : "") + delta);
            if (w.playerWarScore >= 70) {
                addNews(s, "Victory over " + opp.country.name + "! Reparations received.");
                player.treasury += 5_000_000;
                player.approval = clamp(player.approval + 10, 0, 100);
                s.relations.set(s.playerCountryId, w.opponentId, -20);
                s.warsWonByPlayer += 1;
                s.peaceRenegotiationWindows.put(w.opponentId, s.month);
                resolved.add(w);
            } else if (w.playerWarScore <= -70) {
                addNews(s, "Defeat by " + opp.country.name + ". Reparations imposed.");
                player.treasury -= 5_000_000;
                player.approval = clamp(player.approval - 15, 0, 100);
                resolved.add(w);
            }
        }
        s.wars.removeAll(resolved);
        s.warsFoughtTotal += resolved.size();
    }

    private static void maybeSpawnEvent(GameState s, Random rng) {
        int chance = s.difficulty.eventChancePct + Math.max(0, s.pollution / 10);
        if (s.nationalFirewallActive) chance = chance * 70 / 100; // firewall reduces event chance
        if (rng.nextInt(100) >= chance) return;
        EventKind[] kinds = {
            EventKind.NATURAL_DISASTER, EventKind.SCANDAL, EventKind.PANDEMIC,
            EventKind.TECH_BREAKTHROUGH, EventKind.ECON_BOOM, EventKind.PROTEST,
            EventKind.REFUGEE_CRISIS, EventKind.ASSASSINATION_ATTEMPT
        };
        EventKind kind = kinds[rng.nextInt(kinds.length)];
        GameEvent ev = new GameEvent();
        ev.id = "ev-" + s.month + "-" + UUID.randomUUID().toString().substring(0, 6);
        ev.kind = kind;
        ev.month = s.month;
        switch (kind) {
            case NATURAL_DISASTER: {
                ev.title = "Natural Disaster";
                if (s.disasterFundFilled) {
                    s.disasterFundFilled = false;
                    ev.body = "Disaster struck — National Disaster Fund covered all costs automatically!";
                    ev.choices.add(new EventChoice("Fund well spent").approval(6));
                    ev.choices.add(new EventChoice("Replenish fund").approval(3));
                    break;
                }
                int drReduce = s.disasterReliefLevel * 33 + (s.reserveCorpsBuilt ? 50 : 0) + (s.emergencyBroadcastBuilt ? 25 : 0);
                if (drReduce >= 99) {
                    ev.body = "Storm detected — Disaster Relief Agency handled it before damage occurred.";
                    ev.choices.add(new EventChoice("Well done, team!").approval(5));
                    ev.choices.add(new EventChoice("Issue commendations").approval(3).treasury(-100_000));
                } else {
                    ev.body = "A major storm has struck." + (s.disasterReliefLevel > 0 ? " Relief Lv" + s.disasterReliefLevel + " softens impact." : "");
                    long reliefCost = 2_000_000L * (100 - drReduce) / 100;
                    long limitedCost = 500_000L * (100 - drReduce) / 100;
                    int nothingPenalty = -8 * (100 - drReduce) / 100;
                    ev.choices.add(new EventChoice("Emergency relief").treasury(-reliefCost).approval(6));
                    ev.choices.add(new EventChoice("Limited aid").treasury(-limitedCost).approval(1));
                    ev.choices.add(new EventChoice("Do nothing").approval(nothingPenalty));
                }
                break;
            }
            case SCANDAL: {
                ev.title = "Political Scandal";
                ev.body = "A cabinet minister is implicated in corruption.";
                double mult = s.ideology.scandalMultiplier;
                if (s.stateMediaOn) mult *= 2.0;   // state media amplifies its own scandal hits
                ev.choices.add(new EventChoice("Fire the minister publicly").approval(scaleNeg(3, 1.0)));
                ev.choices.add(new EventChoice("Cover it up").treasury(-300_000).approval(scaleNeg(-5, mult)));
                ev.choices.add(new EventChoice("Ignore the press").approval(scaleNeg(-2, mult)));
                break;
            }
            case PANDEMIC: {
                ev.title = "Pandemic Outbreak";
                int prepReduce = s.pandemicPrepLevel * 33; // 0/33/66/99%
                if (prepReduce >= 99) {
                    ev.body = "Pathogen detected, but preparedness infrastructure contained it immediately.";
                    ev.choices.add(new EventChoice("Crisis averted").approval(5));
                    ev.choices.add(new EventChoice("Credit the team").approval(3).treasury(-200_000));
                } else {
                    ev.body = "A new pathogen spreads. Hospitals are stretched."
                            + (s.pandemicPrepLevel > 0 ? " Prep level " + s.pandemicPrepLevel + " softens impact." : "");
                    int basePenalty = s.healthcareRating > 50 ? -5 : -10;
                    int panPenalty = basePenalty * (100 - prepReduce) / 100;
                    long lockdownCost = 4_000_000L * (100 - prepReduce) / 100;
                    long targetedCost = 1_500_000L * (100 - prepReduce) / 100;
                    ev.choices.add(new EventChoice("Nationwide lockdown").treasury(-lockdownCost).approval(2));
                    ev.choices.add(new EventChoice("Targeted measures").treasury(-targetedCost));
                    ev.choices.add(new EventChoice("Let it run").approval(panPenalty));
                }
                break;
            }
            case TECH_BREAKTHROUGH:
                ev.title = "Tech Breakthrough";
                ev.body = "Domestic researchers achieve a breakthrough.";
                ev.choices.add(new EventChoice("Commercialize").treasury(3_000_000).approval(3));
                ev.choices.add(new EventChoice("Keep classified").military(30).approval(1));
                break;
            case ECON_BOOM:
                ev.title = "Economic Boom";
                ev.body = "Markets surge across the country.";
                ev.choices.add(new EventChoice("Cut taxes").treasury(-1_000_000).approval(6));
                ev.choices.add(new EventChoice("Bank the surplus").treasury(4_000_000).approval(1));
                break;
            case PROTEST:
                ev.title = "Mass Protests";
                ev.body = "Demonstrators flood the capital demanding reform.";
                ev.choices.add(new EventChoice("Negotiate").treasury(-1_000_000).approval(5));
                ev.choices.add(new EventChoice("Crack down").approval(-8).military(10));
                ev.choices.add(new EventChoice("Wait it out").approval(-3));
                break;
            case REFUGEE_CRISIS:
                ev.title = "Refugee Crisis";
                ev.body = "Thousands flee a neighboring conflict to your border.";
                ev.choices.add(new EventChoice("Open borders").treasury(-2_000_000).approval(-2).relAll(3));
                ev.choices.add(new EventChoice("Process at camps").treasury(-800_000).approval(-1));
                ev.choices.add(new EventChoice("Seal the border").approval(2).relAll(-3));
                break;
            case ASSASSINATION_ATTEMPT:
                ev.title = "Assassination Attempt";
                ev.body = "An attempt on your life is foiled by security services.";
                ev.choices.add(new EventChoice("Address the nation").approval(8));
                ev.choices.add(new EventChoice("Increase security only").military(15).treasury(-500_000));
                break;
            default:
                return;
        }
        s.pendingEvents.add(ev);
    }

    private static void checkLossConditions(GameState s) {
        CountryState p = s.player();
        if (p.approval <= 5) {
            s.gameOver = true;
            s.gameOverReason = "Impeached: approval collapsed.";
        } else if (p.treasury < -50_000_000L) {
            s.gameOver = true;
            s.gameOverReason = "National bankruptcy.";
        } else if (s.month >= MAX_GAME_MONTHS + s.maxGameMonthsExtension) {
            s.gameOver = true;
            s.gameOverReason = "20 years in office — legacy complete.";
        }
        if (s.gameOver) {
            s.legacyScore = computeLegacy(s);
            computeTitles(s);
        }
    }

    public static int computeLegacy(GameState s) {
        CountryState p = s.player();
        StringBuilder bd = new StringBuilder();
        int score = 0;
        int v;
        v = (int)(p.gdp / 500_000_000L); score += v; if (v != 0) bd.append("GDP: +").append(v).append('\n');
        v = (int)(p.treasury / 10_000_000L); score += v; if (v != 0) bd.append("Treasury: +").append(v).append('\n');
        v = p.approval; score += v; bd.append("Approval: +").append(v).append('\n');
        v = p.military / 10; score += v; if (v != 0) bd.append("Military: +").append(v).append('\n');
        v = s.treaties.size() * 5; score += v; if (v != 0) bd.append("Treaties: +").append(v).append('\n');
        v = s.warsWonByPlayer * 15; score += v; if (v != 0) bd.append("Wars won: +").append(v).append('\n');
        v = s.spaceMilestonesCompleted.size() * 20; score += v; if (v != 0) bd.append("Space: +").append(v).append('\n');
        v = p.researched.size() * 8; score += v; if (v != 0) bd.append("Tech: +").append(v).append('\n');
        v = s.achievements.size() * 10; score += v; if (v != 0) bd.append("Achievements: +").append(v).append('\n');
        v = s.elections.size() * 5; score += v; if (v != 0) bd.append("Elections: +").append(v).append('\n');
        v = (int)(s.playerPopulation / 50_000_000L); score += v; if (v != 0) bd.append("Population: +").append(v).append('\n');
        score -= s.corruption; if (s.corruption != 0) bd.append("Corruption: -").append(s.corruption).append('\n');
        score -= s.inflation; if (s.inflation != 0) bd.append("Inflation: -").append(s.inflation).append('\n');
        score -= s.pollution; if (s.pollution != 0) bd.append("Pollution: -").append(s.pollution).append('\n');
        if (s.archivesBuilt) { score += 10; bd.append("Archives: +10\n"); }
        if (s.nationalBrand != null) { score += 5; bd.append("Brand: +5\n"); }
        if (s.pensionFundActive) { score += 8; bd.append("Pension: +8\n"); }
        if (s.monumentBuilt) { score += 15; bd.append("Monument: +15\n"); }
        if (s.aidAgencyActive) { score += 5; bd.append("Aid Agency: +5\n"); }
        if (s.presidentialLibraryBuilt) { score += 20; bd.append("Library: +20\n"); }
        if (s.doomsdayVaultBuilt) { score += 5; bd.append("Vault: +5\n"); }
        v = (s.retirementFundMonthsInvested / 12) * 3; score += v; if (v > 0) bd.append("Retirement: +").append(v).append('\n');
        if (s.worldGovernmentActive) { score += 50; bd.append("World Gov: +50\n"); }
        if (s.memoirWritten) { v = s.achievements.size() * 2 + s.month / 12; score += v; bd.append("Memoir: +").append(v).append('\n'); }
        if (s.alienSignalResolved) { score += 30; bd.append("Alien Signal: +30\n"); }
        if (s.spaceColonyProducing) { score += 50; bd.append("Space Colony: +50\n"); }
        if (s.nukeDisarmamentSigned) { score += 30; bd.append("Disarmament: +30\n"); }
        if (s.globalHealthActive) { score += 10; bd.append("Global Health: +10\n"); }
        v = s.timeCapsuleCount * 3; score += v; if (v > 0) bd.append("Time Capsules: +").append(v).append('\n');
        if (s.terraformComplete) { score += 100; bd.append("Terraform: +100\n"); }
        if (s.amnestyGranted) { score += 5; bd.append("Amnesty: +5\n"); }
        if (s.legacySpeechGiven) { score += 5; bd.append("Legacy Speech: +5\n"); }
        if (s.difficulty == Difficulty.EASY) { bd.append("Easy (-30%)\n"); score = (score * 70) / 100; }
        if (s.difficulty == Difficulty.HARD) { bd.append("Hard (+40%)\n"); score = (score * 140) / 100; }
        s.legacyBreakdown = bd.toString();
        return Math.max(0, score);
    }

    // ===== Player actions =====

    public static ActionResult startBuild(GameState s, String countryId, BuildingType type) {
        CountryState cs = s.countries.get(countryId);
        if (cs == null) return ActionResult.fail(s, "Unknown country");
        if (cs.treasury < type.cost) return ActionResult.fail(s, "Insufficient treasury");
        cs.treasury -= type.cost;
        cs.buildQueue.add(new BuildOrder(type, s.month + type.buildMonths));
        return ActionResult.ok(s);
    }

    public static ActionResult startResearch(GameState s, String countryId, TechNode tech) {
        CountryState cs = s.countries.get(countryId);
        if (cs == null) return ActionResult.fail(s, "Unknown country");
        if (cs.treasury < tech.cost) return ActionResult.fail(s, "Insufficient treasury");
        if (cs.researched.contains(tech.id)) return ActionResult.fail(s, "Already researched");
        for (ResearchProgress rp : cs.researchQueue) {
            if (rp.techId.equals(tech.id)) return ActionResult.fail(s, "Already researching");
        }
        for (String pre : tech.prereqs) {
            if (!cs.researched.contains(pre)) return ActionResult.fail(s, "Missing prerequisite: " + pre);
        }
        cs.treasury -= tech.cost;
        int months = tech.researchMonths;
        if (countryId.equals(s.playerCountryId)) {
            if (s.advisors.contains(AdvisorType.SCIENCE)) months = (months * 80) / 100;
            if (s.ideology == Ideology.TECHNOCRACY)      months = (months * 70) / 100;
            if (s.ideology == Ideology.THEOCRACY)        months = (months * 125) / 100;
            if (s.educationIndex > 60) months = (months * 85) / 100;  // high education bonus
        }
        months = Math.max(1, months);
        cs.researchQueue.add(new ResearchProgress(tech.id, s.month + months));
        return ActionResult.ok(s);
    }

    public static ActionResult proposeTreaty(GameState s, String withId, TreatyType type) {
        int rel = s.relations.get(s.playerCountryId, withId);
        int threshold;
        switch (type) {
            case NON_AGGRESSION: threshold = -20; break;
            case TRADE:          threshold = 0;   break;
            case OPEN_BORDERS:   threshold = 20;  break;
            case DEFENSE:        threshold = 40;  break;
            case ALLIANCE:       threshold = 60;  break;
            default:             threshold = 0;
        }
        if (s.advisors.contains(AdvisorType.FOREIGN)) threshold -= 10;  // diplomat relaxes the bar
        threshold -= s.ideology.treatyThresholdRelax;
        threshold += s.creditRating.treatyPenalty;  // bad credit = harder treaties
        CountryState other = s.countries.get(withId);
        String otherName = other != null ? other.country.name : withId;
        if (rel < threshold) return ActionResult.fail(s, otherName + " refuses (relations too low).");
        if (hasTreaty(s, withId, type)) return ActionResult.fail(s, "Treaty already in place.");
        long bonus = 0;
        if (type == TreatyType.TRADE) bonus = 200_000;
        else if (type == TreatyType.OPEN_BORDERS) bonus = 100_000;
        s.treaties.add(new Treaty(type, withId, s.month, bonus, 15));
        s.relations.adjust(s.playerCountryId, withId, 15);
        if (bonus > 0) s.player().gdp += bonus;
        addNews(s, "Signed " + type.label + " with " + otherName + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult declareWar(GameState s, String againstId) {
        if (atWarWith(s, againstId)) return ActionResult.fail(s, "Already at war.");
        for (Treaty t : s.treaties) {
            if (t.withCountryId.equals(againstId) && t.type == TreatyType.ALLIANCE) {
                return ActionResult.fail(s, "Cannot declare war on an ally.");
            }
        }
        s.wars.add(new War(againstId, s.month));
        s.relations.set(s.playerCountryId, againstId, -80);
        s.warsDeclaredByPlayer += 1;
        CountryState other = s.countries.get(againstId);
        addNews(s, "War declared on " + (other != null ? other.country.name : againstId) + "!");
        return ActionResult.ok(s);
    }

    public static ActionResult suePeace(GameState s, String withId) {
        War found = null;
        for (War w : s.wars) if (w.opponentId.equals(withId)) { found = w; break; }
        if (found == null) return ActionResult.fail(s, "Not at war.");
        long cost = Math.max(0, -found.playerWarScore) * 100_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $" + cost + " for reparations.");
        s.player().treasury -= cost;
        s.wars.remove(found);
        CountryState other = s.countries.get(withId);
        addNews(s, "Peace with " + (other != null ? other.country.name : withId) + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult hostSummit(GameState s, SummitTopic topic) {
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Insufficient treasury to host.");
        Summit summit = new Summit();
        summit.id = "summit-" + s.month + "-" + UUID.randomUUID().toString().substring(0, 6);
        summit.topic = topic;
        summit.hostId = s.playerCountryId;
        summit.monthHeld = s.month;
        for (String id : s.countries.keySet()) {
            if (id.equals(s.playerCountryId)) continue;
            if (s.relations.get(s.playerCountryId, id) > -30) summit.attendees.add(id);
        }
        s.player().treasury -= cost;
        s.player().approval = Math.min(100, s.player().approval + 4);
        for (String a : summit.attendees) s.relations.adjust(s.playerCountryId, a, 5);
        s.summits.add(summit);
        addNews(s, "Hosted " + topic.label + " summit (" + summit.attendees.size() + " attendees).");
        return ActionResult.ok(s);
    }

    public static ActionResult voteOnSummit(GameState s, String summitId, boolean support) {
        Summit found = null;
        for (Summit summit : s.summits) if (summit.id.equals(summitId)) { found = summit; break; }
        if (found == null) return ActionResult.fail(s, "Summit not found.");
        if (found.resolved) return ActionResult.fail(s, "Already resolved.");
        boolean passed = support && new Random().nextInt(100) < 60;
        found.resolved = true;
        found.playerVote = support;
        found.passed = passed;
        if (passed) s.player().approval = Math.min(100, s.player().approval + 3);
        addNews(s, "Summit " + found.topic.label + ": " + (passed ? "passed" : "failed") + ".");
        return ActionResult.ok(s);
    }

    public static GameState resolveEvent(GameState s, String eventId, int choiceIndex) {
        GameEvent ev = null;
        for (GameEvent e : s.pendingEvents) if (e.id.equals(eventId)) { ev = e; break; }
        if (ev == null || choiceIndex < 0 || choiceIndex >= ev.choices.size()) return s;
        EventChoice ch = ev.choices.get(choiceIndex);
        CountryState p = s.player();
        p.treasury += ch.treasuryDelta;
        int approvalDelta = ch.approvalDelta;
        if (s.mediaCensorshipActive && approvalDelta < 0) approvalDelta /= 2;
        p.approval = clamp(p.approval + approvalDelta, 0, 100);
        p.military += ch.militaryDelta;
        if (ch.relationDeltaAll != 0) {
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, ch.relationDeltaAll);
            }
        }
        s.pendingEvents.remove(ev);
        // Secret society: accepting (choice 0) sets betrayal flag
        if (ev.id.startsWith("secret-") && choiceIndex == 0) {
            s.secretSocietyBetrayalPending = true;
            s.corruption = clamp(s.corruption + 10, 0, 100);
        }
        if (ev.id.startsWith("alien-signal-")) {
            s.alienSignalResolved = true;
            if (choiceIndex == 2) s.doomsdayClock = clamp(s.doomsdayClock + 3, 0, 12);
        }
        if (ev.id.startsWith("lobby-") && choiceIndex == 0) {
            s.corruption = clamp(s.corruption + 8, 0, 100);
        }
        addNews(s, ev.title + " -> " + ch.label);
        return s;
    }

    // ===== Helpers =====

    private static boolean hasTreaty(GameState s, String withId, TreatyType type) {
        for (Treaty t : s.treaties) {
            if (t.withCountryId.equals(withId) && t.type == type) return true;
        }
        return false;
    }

    private static boolean atWarWith(GameState s, String countryId) {
        for (War w : s.wars) if (w.opponentId.equals(countryId)) return true;
        return false;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void addNews(GameState s, String text) {
        s.news.add(new NewsItem(s.month, text));
        while (s.news.size() > MAX_NEWS) s.news.remove(0);
    }

    // ===== Sanctions =====

    public static ActionResult toggleSanction(GameState s, String targetId) {
        if (targetId.equals(s.playerCountryId)) return ActionResult.fail(s, "Cannot sanction self.");
        Sanction existing = null;
        for (Sanction x : s.sanctions) if (x.targetId.equals(targetId)) { existing = x; break; }
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        if (existing != null) {
            s.sanctions.remove(existing);
            s.relations.adjust(s.playerCountryId, targetId, +10);
            addNews(s, "Lifted sanctions on " + name + ".");
        } else {
            s.sanctions.add(new Sanction(targetId, s.month));
            s.relations.adjust(s.playerCountryId, targetId, -25);
            addNews(s, "Imposed sanctions on " + name + ".");
        }
        return ActionResult.ok(s);
    }

    private static void tickSanctions(GameState s) {
        if (s.sanctions.isEmpty()) return;
        CountryState player = s.player();
        for (Sanction san : s.sanctions) {
            CountryState target = s.countries.get(san.targetId);
            if (target == null) continue;
            target.gdp = Math.max(0, target.gdp - SANCTION_TARGET_GDP_DRAIN);
            player.gdp = Math.max(0, player.gdp - SANCTION_SELF_GDP_DRAIN);
        }
    }

    // ===== Loans =====

    public static ActionResult takeLoan(GameState s) {
        if (s.debtJubileeUsed && s.month < s.jubileeNoLoanUntilMonth)
            return ActionResult.fail(s, "Loans blocked until month " + s.jubileeNoLoanUntilMonth + " (debt jubilee).");
        CountryState p = s.player();
        // Cap total outstanding to 5 tranches to keep it from spiraling.
        long outstanding = 0;
        for (Loan l : s.loans) outstanding += l.remainingPrincipal;
        if (outstanding >= LOAN_TRANCHE * 5) {
            return ActionResult.fail(s, "Credit limit reached (5 active tranches).");
        }
        Loan loan = new Loan();
        loan.id = "loan-" + s.month + "-" + java.util.UUID.randomUUID().toString().substring(0, 6);
        loan.originalPrincipal = LOAN_TRANCHE;
        loan.remainingPrincipal = LOAN_TRANCHE;
        int effectiveRate = s.federalReserveEstablished ? LOAN_RATE_BPS - 100 : LOAN_RATE_BPS;
        loan.annualInterestBps = effectiveRate;
        loan.termMonths = LOAN_TERM_MONTHS;
        loan.startedMonth = s.month;
        s.loans.add(loan);
        p.treasury += LOAN_TRANCHE;
        s.nationalDebt += LOAN_TRANCHE;
        addNews(s, "Borrowed " + (LOAN_TRANCHE / 1_000_000) + "M at "
                + (effectiveRate / 100.0) + "% for " + LOAN_TERM_MONTHS + " months.");
        return ActionResult.ok(s);
    }

    private static void tickLoans(GameState s) {
        if (s.loans.isEmpty()) return;
        CountryState p = s.player();
        java.util.Iterator<Loan> it = s.loans.iterator();
        while (it.hasNext()) {
            Loan l = it.next();
            long principalPayment = l.originalPrincipal / l.termMonths;
            long interestPayment = (l.remainingPrincipal * l.annualInterestBps) / 10_000 / 12;
            long payment = principalPayment + interestPayment;
            p.treasury -= payment;
            l.remainingPrincipal -= principalPayment;
            if (l.remainingPrincipal <= 0) {
                it.remove();
                addNews(s, "Loan repaid in full.");
            }
        }
    }

    // ===== Elections =====

    private static void maybeRunElection(GameState s) {
        if (s.month == 0 || s.month % ELECTION_INTERVAL_MONTHS != 0) return;
        if (s.electionsAbolished) return;
        if (s.emergencyActive) { addNews(s, "Elections suspended under state of emergency."); return; }
        // Don't fire if we've already recorded an election this month.
        for (Election e : s.elections) if (e.month == s.month) return;
        int approval = s.player().approval;
        int campaignBonus = (int)(s.campaignFundInvested / 1_000_000) * 5;
        int effectiveApproval = Math.min(100, approval + campaignBonus);
        int needed = s.difficulty.electionThreshold + (s.ideology == Ideology.TECHNOCRACY ? 5 : 0);
        boolean won = effectiveApproval >= needed;
        s.elections.add(new Election(s.month, effectiveApproval, won));
        s.campaignFundInvested = 0; // reset for next cycle
        if (won) {
            addNews(s, "Re-elected with " + effectiveApproval + "% effective approval"
                    + (campaignBonus > 0 ? " (+" + campaignBonus + "% from campaign)" : "") + ".");
            s.player().approval = Math.min(100, approval + 5);
            issueReportCard(s);
        } else {
            addNews(s, "Lost election at " + effectiveApproval + "% (needed " + needed + "%).");
            s.gameOver = true;
            s.gameOverReason = "Lost re-election (needed " + needed + "% approval).";
        }
    }

    // ===== Espionage =====

    public static ActionResult runEspionage(GameState s, String targetId, EspionageOp op) {
        if (targetId.equals(s.playerCountryId)) return ActionResult.fail(s, "Cannot spy on self.");
        CountryState player = s.player();
        if (!hasBuilding(player, BuildingType.INTEL_AGENCY)) {
            return ActionResult.fail(s, "Requires an Intelligence HQ.");
        }
        if (player.treasury < op.cost) return ActionResult.fail(s, "Insufficient funds.");
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown target.");

        player.treasury -= op.cost;
        int bonus = player.researched.contains("cyber_warfare") ? 15 : 0;
        if (s.advisors.contains(AdvisorType.SPYMASTER)) bonus += 20;
        if (s.diplomaticImmunityGranted) bonus += 20;
        int roll = new java.util.Random().nextInt(100);
        boolean success = roll < (op.baseSuccessPct + bonus);
        int caughtCutoff = s.advisors.contains(AdvisorType.SPYMASTER) ? 90 : 80;
        if (s.diplomaticImmunityGranted) caughtCutoff = Math.min(95, caughtCutoff + 5);
        boolean caught = roll >= caughtCutoff;
        String tname = target.country.name;

        if (success) {
            s.successfulSpyOps += 1;
            switch (op) {
                case SPY:
                    s.intelReports.add(new IntelReport(targetId, s.month, target));
                    addNews(s, "Spy report on " + tname + ": treasury "
                            + (target.treasury / 1_000_000) + "M, military " + target.military
                            + ", buildings " + target.buildings.size() + ". (Intel report saved)");
                    break;
                case SABOTAGE:
                    if (!target.buildings.isEmpty()) {
                        int idx = new java.util.Random().nextInt(target.buildings.size());
                        Building lost = target.buildings.remove(idx);
                        addNews(s, "Sabotaged " + lost.type.displayName + " in " + tname + ".");
                    } else {
                        addNews(s, "Sabotage on " + tname + " found no targets.");
                    }
                    break;
                case STEAL:
                    String stolen = null;
                    for (String t : target.researched) {
                        if (!player.researched.contains(t)) { stolen = t; break; }
                    }
                    if (stolen != null) {
                        player.researched.add(stolen);
                        addNews(s, "Stole tech '" + stolen + "' from " + tname + ".");
                    } else {
                        addNews(s, "No new tech to steal from " + tname + ".");
                    }
                    break;
            }
        } else {
            addNews(s, "Espionage operation on " + tname + " failed.");
        }
        if (caught) {
            s.relations.adjust(s.playerCountryId, targetId, -20);
            player.approval = clamp(player.approval - 3, 0, 100);
            addNews(s, tname + " caught our operatives — diplomatic incident.");
        }
        return ActionResult.ok(s);
    }

    private static boolean hasBuilding(CountryState cs, BuildingType type) {
        for (Building b : cs.buildings) if (b.type == type && b.active) return true;
        return false;
    }

    // ===== Achievements =====

    private static void unlock(GameState s, AchievementId id) {
        for (Achievement a : s.achievements) if (a.id == id) return;
        s.achievements.add(new Achievement(id, s.month));
        addNews(s, "Achievement unlocked: " + id.title);
    }

    private static void checkAchievements(GameState s) {
        CountryState p = s.player();
        if (!p.buildings.isEmpty()) unlock(s, AchievementId.FIRST_BUILD);
        if (p.treasury >= 1_000_000_000L) unlock(s, AchievementId.BILLIONAIRE);
        if (p.approval >= 90) unlock(s, AchievementId.BELOVED);
        if (s.warsDeclaredByPlayer == 0 && s.month >= 12 * 10) unlock(s, AchievementId.PACIFIST_DECADE);
        if (s.warsWonByPlayer >= 1) unlock(s, AchievementId.CONQUEROR);
        if (s.treaties.size() >= 5) unlock(s, AchievementId.DIPLOMAT);
        if (p.researched.size() >= 5) unlock(s, AchievementId.SCIENTIST);
        if (s.successfulSpyOps >= 3) unlock(s, AchievementId.SPYMASTER);
        int playerHostedSummits = 0;
        for (Summit summit : s.summits) if (summit.hostId.equals(s.playerCountryId)) playerHostedSummits++;
        if (playerHostedSummits >= 3) unlock(s, AchievementId.SUMMIT_HOST);
        for (Election e : s.elections) if (e.won) { unlock(s, AchievementId.SURVIVOR); break; }
    }

    @SuppressWarnings("unused")  // reserved for future per-category checks
    private static EnumSet<BuildingType> categoryFilter() { return EnumSet.allOf(BuildingType.class); }

    // ===== Cabinet =====

    public static ActionResult hireAdvisor(GameState s, AdvisorType type) {
        if (s.advisors.contains(type)) return ActionResult.fail(s, "Already hired.");
        if (s.advisors.size() >= MAX_ADVISORS) {
            return ActionResult.fail(s, "Cabinet full (max " + MAX_ADVISORS + "). Fire one first.");
        }
        if (s.player().treasury < type.monthlySalary * 3) {
            return ActionResult.fail(s, "Need at least 3 months' salary in treasury.");
        }
        s.advisors.add(type);
        addNews(s, "Hired " + type.displayName + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult fireAdvisor(GameState s, AdvisorType type) {
        if (!s.advisors.remove(type)) return ActionResult.fail(s, "Not in cabinet.");
        s.player().approval = clamp(s.player().approval - 2, 0, 100);  // bit of political fallout
        addNews(s, "Dismissed " + type.displayName + ".");
        return ActionResult.ok(s);
    }

    private static void tickAdvisors(GameState s) {
        if (s.advisors.isEmpty()) return;
        CountryState p = s.player();
        long salaries = 0;
        for (AdvisorType a : s.advisors) salaries += a.monthlySalary;
        p.treasury -= salaries;
        if (s.advisors.contains(AdvisorType.DEFENSE))  p.military += 15;
        if (s.advisors.contains(AdvisorType.INTERIOR)) p.approval = clamp(p.approval + 1, 0, 100);
    }

    // ===== Pollution =====

    private static void tickPollution(GameState s, Random rng) {
        int delta = 0;
        for (CountryState cs : s.countries.values()) {
            for (Building b : cs.buildings) {
                if (!b.active) continue;
                if (b.type == BuildingType.COAL_PLANT || b.type == BuildingType.OIL_REFINERY) delta += 1;
                else if (b.type == BuildingType.SOLAR_FARM || b.type == BuildingType.GARDEN) delta -= 1;
            }
        }
        // Renewables tech accelerates cleanup
        if (s.player().researched.contains("renewables")) delta -= 2;
        s.pollution = clamp(s.pollution + delta, 0, 100);

        // High pollution sometimes triggers a climate event regardless of base chance
        if (s.pollution > 60 && rng.nextInt(100) < (s.pollution - 60) / 2) {
            CountryState p = s.player();
            p.approval = clamp(p.approval - 3, 0, 100);
            p.treasury -= 500_000;
            addNews(s, "Climate damage: pollution " + s.pollution + "/100 — approval and treasury hit.");
        }
    }

    // ===== Propaganda =====

    public static ActionResult propaganda(GameState s) {
        CountryState p = s.player();
        long cost = 800_000L + (s.propagandaPushesThisYear * 600_000L);  // gets pricier each push
        if (s.ideology == Ideology.AUTOCRACY) cost = (cost * 75) / 100;  // autocrat discount
        if (s.stateMediaOn)                   cost = cost / 2;            // state media discount
        if (p.treasury < cost) return ActionResult.fail(s, "Need " + (cost / 1_000_000) + "M for a press push.");
        int boost = Math.max(2, 8 - s.propagandaPushesThisYear * 2);     // diminishing returns
        boost += s.mediaPower / 25;  // media empire amplifies propaganda (+0 to +4)
        p.treasury -= cost;
        p.approval = clamp(p.approval + boost, 0, 100);
        s.propagandaPushesThisYear += 1;
        addNews(s, "Propaganda push #" + s.propagandaPushesThisYear + " this year: +" + boost + "% approval (cost "
                + (cost / 1_000_000) + "M).");
        return ActionResult.ok(s);
    }

    // ===== Resource markets =====

    public static ActionResult sellResources(GameState s) {
        if (s.lastResourceSaleMonth == s.month) {
            return ActionResult.fail(s, "Already sold this month.");
        }
        CountryState p = s.player();
        long revenue = 0;
        for (Building b : p.buildings) {
            if (!b.active) continue;
            if (b.type == BuildingType.GOLD_MINE)    revenue += 1_200_000;
            if (b.type == BuildingType.OIL_REFINERY) revenue += 1_500_000;
            if (b.type == BuildingType.COAL_PLANT)   revenue += 500_000;
        }
        if (revenue == 0) return ActionResult.fail(s, "Nothing to sell — no mines/refineries/plants active.");
        p.treasury += revenue;
        s.lastResourceSaleMonth = s.month;
        addNews(s, "Sold raw output to world markets for " + (revenue / 1_000_000) + "M.");
        return ActionResult.ok(s);
    }

    // ===== Doomsday Clock =====

    private static void tickDoomsdayClock(GameState s) {
        if (s.month % 3 != 0) return;  // quarterly update
        int delta = 0;
        // Escalation
        for (CountryState cs : s.countries.values()) {
            for (Building b : cs.buildings) if (b.active && b.type == BuildingType.NUCLEAR_SILO) delta++;
        }
        delta += s.proxyWars.size();
        delta += s.wars.size();
        // De-escalation
        delta -= s.treaties.size() / 3;
        int playerSummits = 0;
        for (Summit summit : s.summits) if (summit.hostId.equals(s.playerCountryId)) playerSummits++;
        delta -= playerSummits / 2;
        if (s.peacePrizeAwarded) delta -= 2;
        s.doomsdayClock = clamp(s.doomsdayClock + delta, 0, 12);
        if (s.doomsdayClock >= 12) {
            if (s.bunkerBuilt) {
                s.bunkerBuilt = false;
                s.doomsdayClock = 6;
                addNews(s, "DOOMSDAY averted! Underground bunker absorbed the catastrophe. Bunker destroyed.");
            } else {
                for (CountryState cs : s.countries.values()) {
                    cs.gdp = cs.gdp / 2;
                    cs.approval = clamp(cs.approval - 20, 0, 100);
                }
                s.player().approval = clamp(s.player().approval - 15, 0, 100);
                s.doomsdayClock = 8;
                addNews(s, "DOOMSDAY: Global catastrophe! All nations lose 50% GDP. Clock reset to 8.");
            }
        }
    }

    // ===== National Museum =====

    public static ActionResult buildMuseum(GameState s) {
        if (s.museumBuilt) return ActionResult.fail(s, "Already built.");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $5M.");
        s.player().treasury -= cost;
        s.museumBuilt = true;
        addNews(s, "National Museum opened! +2 culture/mo, +1 tourism/mo, +5 legacy score.");
        return ActionResult.ok(s);
    }

    private static void tickMuseum(GameState s, Random rng) {
        if (!s.museumBuilt) return;
        s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
        s.monthlyTourismRevenue += 100_000;
        // Occasional artifact event (5% per turn)
        if (rng.nextInt(100) < 5) {
            GameEvent ev = new GameEvent();
            ev.id = "artifact-" + s.month;
            ev.kind = EventKind.TECH_BREAKTHROUGH;
            ev.title = "Museum: Ancient Artifact Discovered";
            ev.body = "Archaeologists unearthed a priceless artifact during museum expansion.";
            ev.choices.add(new EventChoice("Sell to collector").treasury(3_000_000));
            ev.choices.add(new EventChoice("Keep for national pride").approval(5));
            ev.month = s.month;
            s.pendingEvents.add(ev);
        }
    }

    // ===== Black Ops Budget =====

    public static ActionResult setBlackOpsBudget(GameState s, int level) {
        if (level < 0 || level > 5) return ActionResult.fail(s, "Level must be 0-5.");
        s.blackOpsBudget = level;
        if (level == 0) addNews(s, "Black ops budget shut down.");
        else addNews(s, "Black ops budget set to $" + level + "M/mo (espionage +" + (level * 5) + "%).");
        return ActionResult.ok(s);
    }

    private static void tickBlackOps(GameState s, Random rng) {
        if (s.blackOpsBudget == 0) return;
        s.player().treasury -= s.blackOpsBudget * 1_000_000L;
        // Exposure risk: 5% per turn
        if (rng.nextInt(100) < 5) {
            s.blackOpsBudget = 0;
            s.player().approval = clamp(s.player().approval - 12, 0, 100);
            s.corruption = clamp(s.corruption + 15, 0, 100);
            addNews(s, "BLACK OPS EXPOSED! Secret budget revealed. Approval -12, corruption +15.");
        }
    }

    // ===== Brain Gain Program =====

    public static ActionResult startBrainGain(GameState s) {
        if (s.brainGainActive) return ActionResult.fail(s, "Program already running.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M.");
        s.player().treasury -= cost;
        s.brainGainActive = true;
        s.brainGainFinishMonth = s.month + 12;
        addNews(s, "Brain Gain Program launched — recruiting foreign scientists (12 months).");
        return ActionResult.ok(s);
    }

    private static void tickBrainGain(GameState s) {
        if (!s.brainGainActive) return;
        if (s.month < s.brainGainFinishMonth) return;
        s.brainGainActive = false;
        s.educationIndex = clamp(s.educationIndex + 10, 0, 100);
        // Auto-unlock one random unresearched tech
        java.util.List<String> available = new ArrayList<>();
        for (String techId : new String[]{"renewables","adv_medicine","cyber_warfare","ai","nuclear","space_program","biotech","drone_swarms"}) {
            if (!s.player().researched.contains(techId)) available.add(techId);
        }
        if (!available.isEmpty()) {
            String unlocked = available.get(new Random().nextInt(available.size()));
            s.player().researched.add(unlocked);
            addNews(s, "Brain Gain complete! Education +10, auto-unlocked tech: " + unlocked + ".");
        } else {
            addNews(s, "Brain Gain complete! Education +10 (all techs already researched).");
        }
    }

    // ===== Trade Caravans =====

    private static void tickTradeCaravans(GameState s) {
        // Caravan routes: for every trade treaty with a "neighbor" (approximated: first 10 countries by ID proximity)
        int caravans = 0;
        for (Treaty t : s.treaties) {
            if (t.type == TreatyType.TRADE || t.type == TreatyType.OPEN_BORDERS) caravans++;
        }
        caravans = Math.min(caravans, 8);  // cap at 8 overland routes
        s.tradeCaravanCount = caravans;
        long income = caravans * 100_000L;
        s.tradeCaravanIncome = income;
        s.player().treasury += income;
    }

    // ===== Diplomatic Incidents =====

    private static void maybeDiplomaticIncident(GameState s, Random rng) {
        if (rng.nextInt(100) >= 4) return;
        String[] ids = s.countries.keySet().toArray(new String[0]);
        if (ids.length < 2) return;
        String foreignId;
        do { foreignId = ids[rng.nextInt(ids.length)]; } while (foreignId.equals(s.playerCountryId));
        CountryState foreign = s.countries.get(foreignId);
        String name = foreign != null ? foreign.country.name : foreignId;

        String[] titles = {"Embassy Attack in " + name, "Diplomat Expelled by " + name, "Spy Caught in " + name};
        int pick = rng.nextInt(titles.length);

        GameEvent ev = new GameEvent();
        ev.id = "incident-" + s.month + "-" + foreignId;
        ev.kind = EventKind.SCANDAL;
        ev.title = titles[pick];
        ev.body = "A diplomatic incident with " + name + " requires your response.";
        final String fid = foreignId;
        ev.choices.add(new EventChoice("Escalate (show strength)").approval(2).military(10));
        ev.choices.add(new EventChoice("De-escalate (preserve peace)").approval(-1));
        ev.choices.add(new EventChoice("Ignore").approval(-3));
        ev.month = s.month;
        s.pendingEvents.add(ev);
    }

    // ===== Print Money =====

    public static ActionResult printMoney(GameState s) {
        if (s.currencyPegTargetId != null) return ActionResult.fail(s, "Cannot print money while currency is pegged.");
        if (s.month - s.lastPrintMonth < 6) {
            return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastPrintMonth)) + " months.");
        }
        s.player().treasury += 5_000_000;
        s.nationalDebt += 5_000_000;
        s.inflation = clamp(s.inflation + 8, 0, 100);
        s.lastPrintMonth = s.month;
        addNews(s, "Central bank printed $5M. Inflation +8. National debt rises.");
        return ActionResult.ok(s);
    }

    // ===== War Crimes Tribunal =====

    public static ActionResult fileWarCrimes(GameState s, String targetId) {
        if (s.warCrimesConvictions.contains(targetId)) return ActionResult.fail(s, "Already convicted.");
        // Must have won a war against them (they're not in active wars + we won before)
        if (s.warsWonByPlayer == 0) return ActionResult.fail(s, "Must have won a war first.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M to file.");
        s.player().treasury -= cost;
        boolean success = new Random().nextInt(100) < 70;
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        if (success) {
            s.warCrimesConvictions.add(targetId);
            if (target != null) target.military = Math.min(target.military, 200); // cap
            s.player().approval = clamp(s.player().approval + 8, 0, 100);
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, +3);
            }
            addNews(s, "War crimes tribunal convicted " + name + ". Military capped, global approval +8.");
        } else {
            addNews(s, "Tribunal failed to convict " + name + ". Case dismissed.");
        }
        return ActionResult.ok(s);
    }

    private static void maybeWarCrimesAgainstPlayer(GameState s, Random rng) {
        // If player lost a war recently and opponents strong enough
        if (s.warCrimesAgainstPlayer) return;
        // Check if any war ended in player defeat (score <= -70 would have removed it + dealt damage)
        // Simplified: 3% chance if player declared 3+ wars and has low global relations
        if (s.warsDeclaredByPlayer < 3) return;
        long relSum = 0; int count = 0;
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) { relSum += s.relations.get(s.playerCountryId, id); count++; }
        }
        if (count == 0) return;
        int avg = (int)(relSum / count);
        if (avg > -20) return;
        if (rng.nextInt(100) >= 3) return;
        s.warCrimesAgainstPlayer = true;
        s.player().treasury -= 10_000_000;
        s.player().approval = clamp(s.player().approval - 15, 0, 100);
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, -10);
        }
        addNews(s, "WAR CRIMES TRIBUNAL has convicted YOU. $10M reparations, -15 approval, global condemnation.");
    }

    // ===== Diplomatic Marriage =====

    public static ActionResult proposeMarriage(GameState s, String targetId) {
        if (s.marriagePartnerId != null) return ActionResult.fail(s, "Already in a state marriage.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M for ceremony.");
        int rel = s.relations.get(s.playerCountryId, targetId);
        if (rel < 30) return ActionResult.fail(s, "Relations too low (need 30+).");
        s.player().treasury -= cost;
        s.marriagePartnerId = targetId;
        s.relations.set(s.playerCountryId, targetId, Math.max(50, rel));
        s.player().approval = clamp(s.player().approval + 5, 0, 100);
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "State marriage alliance with " + name + "! Relations locked at 50+. They auto-defend you.");
        return ActionResult.ok(s);
    }

    public static ActionResult dissolveMarriage(GameState s) {
        if (s.marriagePartnerId == null) return ActionResult.fail(s, "No active marriage.");
        s.relations.adjust(s.playerCountryId, s.marriagePartnerId, -30);
        s.player().approval = clamp(s.player().approval - 5, 0, 100);
        addNews(s, "State marriage dissolved. -30 relations, -5 approval.");
        s.marriagePartnerId = null;
        return ActionResult.ok(s);
    }

    private static void tickMarriageDefense(GameState s) {
        if (s.marriagePartnerId == null) return;
        // Keep relations at floor of 50
        int rel = s.relations.get(s.playerCountryId, s.marriagePartnerId);
        if (rel < 50) s.relations.set(s.playerCountryId, s.marriagePartnerId, 50);
    }

    // ===== Think Tanks =====

    public static ActionResult fundThinkTank(GameState s) {
        if (s.thinkTankCount >= 3) return ActionResult.fail(s, "Maximum 3 think tanks.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M.");
        s.player().treasury -= cost;
        s.thinkTankCount++;
        addNews(s, "Think tank #" + s.thinkTankCount + " established. Research -10% time (stacks).");
        return ActionResult.ok(s);
    }

    private static void tickThinkTanks(GameState s, Random rng) {
        if (s.thinkTankCount == 0) return;
        // Once per year, generate a policy suggestion event
        if (s.month % 12 != 6) return;
        String[] suggestions = {
            "Analysts recommend investing in renewable energy for long-term GDP gains.",
            "Think tank report: improving civil liberties would attract skilled immigrants.",
            "Policy brief: strengthening naval presence deters piracy and boosts trade.",
            "Economic forecast: lowering tariffs would boost trade route income significantly.",
            "Security assessment: intelligence upgrades would prevent assassination attempts.",
            "Social study: building hospitals is the cheapest way to boost workers faction."
        };
        String pick = suggestions[rng.nextInt(suggestions.length)];
        addNews(s, "THINK TANK INSIGHT: " + pick);
    }

    // ===== Refugee Resettlement =====

    public static ActionResult resettleRefugees(GameState s) {
        if (s.refugeeCamps.isEmpty()) return ActionResult.fail(s, "No refugee camps to resettle from.");
        if (s.month - s.lastResettlementMonth < 6) {
            return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastResettlementMonth)) + " months.");
        }
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M.");
        s.player().treasury -= cost;
        s.lastResettlementMonth = s.month;
        s.playerPopulation += 300_000;
        s.player().gdp += 200_000;
        s.factions.workers = clamp(s.factions.workers - 5, 0, 100);
        addNews(s, "Resettled 300K refugees into workforce. +GDP, +pop, but workers faction -5 (job competition fears).");
        return ActionResult.ok(s);
    }

    // ===== Maritime Piracy =====

    private static void tickPiracy(GameState s, Random rng) {
        // Piracy spawns if trade routes active + no anti-piracy + random chance
        if (!s.piracyActive && s.airlineRoutes > 0 && !s.antiPiracyDeployed && rng.nextInt(100) < 8) {
            s.piracyActive = true;
            addNews(s, "Maritime pirates are disrupting trade routes! Deploy anti-piracy patrols.");
        }
        if (s.piracyActive && !s.antiPiracyDeployed) {
            // Steal 20% of trade route income (reduce treasury by route income * 0.2)
            long stolen = s.airlineRoutes * 80_000L / 5;
            s.player().treasury -= stolen;
        }
        // Anti-piracy patrol suppresses
        if (s.antiPiracyDeployed && s.piracyActive) {
            s.piracyActive = false;
            addNews(s, "Anti-piracy patrol eliminated the threat.");
        }
        // Patrol expires if navy too weak
        if (s.antiPiracyDeployed && s.branches.navy < 20) {
            s.antiPiracyDeployed = false;
            addNews(s, "Navy too weak to maintain anti-piracy patrol.");
        }
    }

    public static ActionResult deployAntiPiracy(GameState s) {
        if (s.antiPiracyDeployed) return ActionResult.fail(s, "Already deployed.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M.");
        if (s.branches.navy < 20) return ActionResult.fail(s, "Need Navy >= 20.");
        s.player().treasury -= cost;
        s.antiPiracyDeployed = true;
        addNews(s, "Anti-piracy patrol deployed. Trade routes protected.");
        return ActionResult.ok(s);
    }

    // ===== Food Security =====

    private static void tickFoodSecurity(GameState s) {
        int supply = 0;
        for (Building b : s.player().buildings) {
            if (b.active && b.type == BuildingType.GARDEN) supply += 12;
        }
        // Trade treaties provide imports
        for (Treaty t : s.treaties) if (t.type == TreatyType.TRADE) supply += 5;
        // Population demand
        int demand = (int) (s.playerPopulation / 20_000_000L);
        // Weather penalty
        if (s.currentWeather == Weather.DROUGHT) supply -= 15;
        if (s.currentWeather == Weather.MONSOON) supply -= 5;
        int delta = supply - demand;
        s.foodSecurity = clamp(s.foodSecurity + delta / 5, 0, 100);
        // Low food security effects
        if (s.foodSecurity < 30) {
            s.player().approval = clamp(s.player().approval - 2, 0, 100);
            s.playerPopulation = Math.max(1_000_000, s.playerPopulation - 50_000);
        } else if (s.foodSecurity > 70) {
            s.playerPopulation += 30_000;
        }
    }

    // ===== Nobel Peace Prize =====

    private static void tickPeacePrize(GameState s) {
        if (s.peacePrizeAwarded) return;
        if (s.armsFactoryActive) return; // arms manufacturing disqualifies
        // Track consecutive months of high approval + peace
        if (s.player().approval > 60 && s.warsDeclaredByPlayer == 0 && s.wars.isEmpty()) {
            s.consecutiveHighApprovalMonths++;
        } else {
            s.consecutiveHighApprovalMonths = 0;
        }
        // Eligibility: 60 months (5 yrs) of peace+approval, 10+ treaties, 3+ summits, liberties > 70
        if (s.consecutiveHighApprovalMonths < 60) return;
        if (s.treaties.size() < 10) return;
        int hostedSummits = 0;
        for (Summit summit : s.summits) if (summit.hostId.equals(s.playerCountryId)) hostedSummits++;
        if (hostedSummits < 3) return;
        if (s.civilLiberties <= 70) return;
        // Award!
        s.peacePrizeAwarded = true;
        s.player().approval = clamp(s.player().approval + 20, 0, 100);
        s.player().treasury += 5_000_000;
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, +15);
        }
        addNews(s, "NOBEL PEACE PRIZE awarded! +20 approval, +$5M, +15 global relations.");
    }

    // ===== Assassination Plots (AI-driven) =====

    private static void maybeAssassinationPlot(GameState s, Random rng) {
        // Any AI country with relations < -60 may attempt
        for (String id : new ArrayList<>(s.countries.keySet())) {
            if (id.equals(s.playerCountryId)) continue;
            int rel = s.relations.get(s.playerCountryId, id);
            if (rel >= -60) continue;
            int attemptChance = s.citizenProtectionActive ? 3 : 5;
            if (rng.nextInt(100) >= attemptChance) continue;
            // Defense modifiers
            int defenseChance = 50;
            if (hasBuilding(s.player(), BuildingType.INTEL_AGENCY)) defenseChance += 20;
            if (s.advisors.contains(AdvisorType.SPYMASTER)) defenseChance += 15;
            if (s.surveillanceActive) defenseChance += 15;
            if (s.citizenProtectionActive) defenseChance += 10;
            boolean foiled = rng.nextInt(100) < defenseChance;
            CountryState attacker = s.countries.get(id);
            String name = attacker != null ? attacker.country.name : id;
            if (foiled) {
                s.assassinationAttemptsSurvived++;
                // Double agent chance
                if (s.doubleAgents.size() < 3 && !s.doubleAgents.contains(id) && rng.nextInt(100) < 30) {
                    s.doubleAgents.add(id);
                    addNews(s, "Enemy spy from " + name + " FLIPPED — now a double agent!");
                }
                s.player().approval = clamp(s.player().approval + 8, 0, 100);
                for (String oid : s.countries.keySet()) {
                    if (!oid.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, oid, +5);
                }
                s.relations.adjust(s.playerCountryId, id, -20);
                addNews(s, "Assassination attempt by " + name + " FOILED! +8 approval, global sympathy.");
            } else if (s.successor != null && !s.successorUsed) {
                s.successorUsed = true;
                s.player().approval = clamp(s.player().approval - 5, 0, 100);
                s.relations.adjust(s.playerCountryId, id, -30);
                addNews(s, "Assassination attempt by " + name + " hit — but your " + s.successor.label + " took over! -5 approval, successor shield used.");
            } else if (s.hasHeir) {
                s.hasHeir = false;
                s.player().approval = clamp(s.player().approval - 3, 0, 100);
                addNews(s, "Assassination attempt by " + name + " — royal heir intervened and saved you! Heir lost.");
            } else {
                s.gameOver = true;
                s.gameOverReason = "Assassinated by agents of " + name + ".";
                addNews(s, "ASSASSINATED by " + name + ". Game over.");
            }
            return;  // max 1 attempt per turn
        }
    }

    // ===== Foreign Debt Collection =====

    public static ActionResult demandReparations(GameState s, String targetId) {
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown target.");
        if (target.gdp >= target.country.baseGdp) {
            return ActionResult.fail(s, target.country.name + " is not economically weakened.");
        }
        if (target.military >= s.player().military) {
            return ActionResult.fail(s, target.country.name + " refuses (too strong militarily).");
        }
        long amount = 5_000_000;
        target.treasury -= amount;
        s.player().treasury += amount;
        s.relations.adjust(s.playerCountryId, targetId, -15);
        addNews(s, "Demanded reparations from " + target.country.name + ": +$5M. Relations hit.");
        return ActionResult.ok(s);
    }

    // ===== Targeted Scandal Leak =====

    public static ActionResult leakScandal(GameState s, String targetId) {
        if (!hasBuilding(s.player(), BuildingType.INTEL_AGENCY)) return ActionResult.fail(s, "Requires Intel HQ.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M.");
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown target.");
        s.player().treasury -= cost;
        String name = target.country.name;
        boolean caught = new Random().nextInt(100) < 25;
        // Damage to target
        target.approval = clamp(target.approval - 10, 0, 100);
        addNews(s, "Planted scandal in " + name + ": their approval -10.");
        if (caught) {
            s.player().approval = clamp(s.player().approval - 5, 0, 100);
            s.relations.adjust(s.playerCountryId, targetId, -20);
            addNews(s, name + " traced the leak — our approval -5, relations -20.");
        }
        return ActionResult.ok(s);
    }

    // ===== Propaganda Leaflet Drops =====

    public static ActionResult dropLeaflets(GameState s, String warOpponentId) {
        War found = null;
        for (War w : s.wars) if (w.opponentId.equals(warOpponentId)) { found = w; break; }
        if (found == null) return ActionResult.fail(s, "Must be at war.");
        Integer lastDrop = s.leafletCooldowns.get(warOpponentId);
        if (lastDrop != null && s.month - lastDrop < 3) {
            return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - lastDrop)) + " months.");
        }
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K.");
        s.player().treasury -= cost;
        s.leafletCooldowns.put(warOpponentId, s.month);
        int bonus = 5 + (s.branches.airForce > 30 ? 5 : 0);  // air force makes leaflets more effective
        found.playerWarScore = Math.min(100, found.playerWarScore + bonus);
        CountryState target = s.countries.get(warOpponentId);
        String name = target != null ? target.country.name : warOpponentId;
        addNews(s, "Leaflet drop over " + name + ": war score +" + bonus + ".");
        return ActionResult.ok(s);
    }

    // ===== Emergency Powers =====

    public static ActionResult declareEmergency(GameState s) {
        if (s.emergencyActive) return ActionResult.fail(s, "Already active.");
        if (s.month - s.lastEmergencyEndMonth < 36) {
            return ActionResult.fail(s, "Cooldown: " + (36 - (s.month - s.lastEmergencyEndMonth)) + " months.");
        }
        s.emergencyActive = true;
        s.emergencyStartMonth = s.month;
        s.player().military += 100;
        addNews(s, "STATE OF EMERGENCY declared. Elections suspended, build costs halved, but freedoms curtailed.");
        return ActionResult.ok(s);
    }

    public static ActionResult endEmergency(GameState s) {
        if (!s.emergencyActive) return ActionResult.fail(s, "Not active.");
        s.emergencyActive = false;
        s.lastEmergencyEndMonth = s.month;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "State of emergency lifted. Elections resume.");
        return ActionResult.ok(s);
    }

    private static void tickEmergencyPowers(GameState s) {
        if (!s.emergencyActive) return;
        s.player().approval = clamp(s.player().approval - 5, 0, 100);
        s.civilLiberties = clamp(s.civilLiberties - 5, 0, 100);
        // Auto-end after 12 months
        if (s.month - s.emergencyStartMonth >= 12) {
            s.emergencyActive = false;
            s.lastEmergencyEndMonth = s.month;
            addNews(s, "Emergency powers expired after 12 months.");
        }
    }

    // ===== Trade Tariffs =====

    public static ActionResult setTariffLevel(GameState s, TariffLevel level) {
        TariffLevel old = s.tariffLevel;
        if (old == level) return ActionResult.fail(s, "Already at " + level.label + ".");
        s.tariffLevel = level;
        // Relation hit with trade partners proportional to tariff level
        for (Treaty t : s.treaties) {
            if (t.type == TreatyType.TRADE) {
                s.relations.adjust(s.playerCountryId, t.withCountryId, level.relationPenaltyPerPartner);
            }
        }
        addNews(s, "Tariff policy set to " + level.label + ".");
        return ActionResult.ok(s);
    }

    private static void tickTariffs(GameState s) {
        if (s.tariffLevel == TariffLevel.FREE_TRADE) return;
        s.inflation = clamp(s.inflation + s.tariffLevel.inflationPush, 0, 100);
        // Protect GDP from sanctions — reduce sanction drain
        // (already applied in tickSanctions/tickMultiEmbargo via the gdp drain; tariff reduces incoming damage)
        // We'll add domestic GDP protection: small monthly GDP bonus from tariff revenue
        long tariffRevenue = s.player().gdp * s.tariffLevel.gdpProtectionPct / 2000;
        s.player().treasury += tariffRevenue;
    }

    // ===== Domestic Surveillance =====

    public static ActionResult toggleSurveillance(GameState s) {
        s.surveillanceActive = !s.surveillanceActive;
        if (s.surveillanceActive) {
            addNews(s, "Domestic surveillance program ACTIVATED. Protests suppressed, liberties eroded.");
        } else {
            addNews(s, "Surveillance program shut down.");
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
        }
        return ActionResult.ok(s);
    }

    private static void tickSurveillance(GameState s) {
        if (!s.surveillanceActive) return;
        s.player().treasury -= 500_000L;
        s.civilLiberties = clamp(s.civilLiberties - 3, 0, 100);
    }

    // ===== Energy Independence =====

    private static void tickEnergyIndex(GameState s) {
        int energy = 0;
        for (Building b : s.player().buildings) {
            if (!b.active) continue;
            if (b.type == BuildingType.COAL_PLANT)  energy += 10;
            if (b.type == BuildingType.SOLAR_FARM)  energy += 12;
            if (b.type == BuildingType.OIL_REFINERY) energy += 8;
        }
        if (s.player().researched.contains("nuclear")) energy += 20;
        if (s.player().researched.contains("renewables")) energy += 10;
        s.energyIndex = clamp(energy, 0, 100);
    }

    // ===== Foreign Embassies =====

    public static ActionResult openEmbassy(GameState s, String targetId) {
        if (s.embassies.contains(targetId)) return ActionResult.fail(s, "Embassy already open.");
        if (s.embassies.size() >= 10) return ActionResult.fail(s, "Maximum 10 embassies.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M.");
        s.player().treasury -= cost;
        s.embassies.add(targetId);
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "Opened embassy in " + name + ". +3 relations/mo passive.");
        return ActionResult.ok(s);
    }

    public static ActionResult closeEmbassy(GameState s, String targetId) {
        if (!s.embassies.remove(targetId)) return ActionResult.fail(s, "No embassy there.");
        addNews(s, "Closed embassy in " + targetId + ".");
        return ActionResult.ok(s);
    }

    private static void tickEmbassies(GameState s) {
        for (String id : s.embassies) {
            s.relations.adjust(s.playerCountryId, id, +3);
        }
    }

    // ===== Military Parades =====

    public static ActionResult hostParade(GameState s) {
        if (s.month - s.lastParadeMonth < 12) {
            return ActionResult.fail(s, "Cooldown: " + (12 - (s.month - s.lastParadeMonth)) + " months.");
        }
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M.");
        s.player().treasury -= cost;
        s.lastParadeMonth = s.month;
        s.factions.military = clamp(s.factions.military + 5, 0, 100);
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "Military parade hosted. +5 military faction, +3 approval, AI deterred for 6 months.");
        return ActionResult.ok(s);
    }

    private static void tickParadeDeterrent(GameState s) {
        // Effect is applied in aiCountryDecisions via lastParadeMonth check — no tick needed
    }

    // ===== Proxy Wars =====

    public static ActionResult startProxyWar(GameState s, String targetId) {
        if (s.proxyWars.size() >= 2) return ActionResult.fail(s, "Maximum 2 proxy wars at once.");
        for (ProxyWar pw : s.proxyWars) if (pw.targetId.equals(targetId)) return ActionResult.fail(s, "Already running.");
        long cost = 5_000_000L;
        CountryState p = s.player();
        if (p.treasury < cost) return ActionResult.fail(s, "Need $5M to fund rebels.");
        if (p.military < 20) return ActionResult.fail(s, "Need arms to supply (20 military).");
        p.treasury -= cost;
        p.military -= 20;
        s.proxyWars.add(new ProxyWar(targetId, s.month));
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "Proxy war launched inside " + name + ". Deniable (for now).");
        return ActionResult.ok(s);
    }

    public static ActionResult endProxyWar(GameState s, String targetId) {
        ProxyWar found = null;
        for (ProxyWar pw : s.proxyWars) if (pw.targetId.equals(targetId)) { found = pw; break; }
        if (found == null) return ActionResult.fail(s, "No proxy war with that target.");
        s.proxyWars.remove(found);
        addNews(s, "Proxy war funding to " + targetId + " cut off.");
        return ActionResult.ok(s);
    }

    private static void tickProxyWars(GameState s, Random rng) {
        java.util.Iterator<ProxyWar> it = s.proxyWars.iterator();
        while (it.hasNext()) {
            ProxyWar pw = it.next();
            CountryState target = s.countries.get(pw.targetId);
            if (target == null) { it.remove(); continue; }
            target.military = Math.max(0, target.military - 15);
            target.gdp = Math.max(0, target.gdp - target.gdp / 33);  // ~3% per month
            // Detection chance 30%
            if (rng.nextInt(100) < 30) {
                s.relations.adjust(s.playerCountryId, pw.targetId, -25);
                for (String id : s.countries.keySet()) {
                    if (!id.equals(s.playerCountryId) && !id.equals(pw.targetId))
                        s.relations.adjust(s.playerCountryId, id, -5);
                }
                s.player().approval = clamp(s.player().approval - 4, 0, 100);
                addNews(s, "Proxy war in " + target.country.name + " EXPOSED! Global condemnation.");
                it.remove();
            }
        }
    }

    // ===== Sovereign Wealth Fund =====

    public static ActionResult depositToFund(GameState s, long amount) {
        if (amount < 10_000_000) return ActionResult.fail(s, "Minimum deposit: $10M.");
        if (s.player().treasury < amount) return ActionResult.fail(s, "Insufficient treasury.");
        s.player().treasury -= amount;
        s.sovereignFund.balance += amount;
        s.sovereignFund.lastDepositMonth = s.month;
        addNews(s, "Deposited " + (amount / 1_000_000) + "M into Sovereign Wealth Fund.");
        return ActionResult.ok(s);
    }

    public static ActionResult withdrawFromFund(GameState s, long amount) {
        if (s.sovereignFund.balance < amount) return ActionResult.fail(s, "Fund balance too low.");
        if (s.month - s.sovereignFund.lastDepositMonth < 3) {
            return ActionResult.fail(s, "3-month lockup. " + (3 - (s.month - s.sovereignFund.lastDepositMonth)) + " months left.");
        }
        s.sovereignFund.balance -= amount;
        s.player().treasury += amount;
        addNews(s, "Withdrew " + (amount / 1_000_000) + "M from Sovereign Fund.");
        return ActionResult.ok(s);
    }

    private static void tickSovereignFund(GameState s) {
        if (s.sovereignFund.balance <= 0) return;
        // Growth linked to market index (base 1000). If index=1200 → +0.2%/mo growth
        double growthRate = (s.marketIndex - 1000.0) / 100000.0;  // small monthly %
        growthRate = Math.max(-0.005, growthRate);  // floor at -0.5%/mo
        long growth = (long) (s.sovereignFund.balance * growthRate);
        s.sovereignFund.balance = Math.max(0, s.sovereignFund.balance + growth);
    }

    // ===== Propaganda Radio =====

    public static ActionResult buildPropagandaRadio(GameState s) {
        if (s.propagandaRadioBuilt) return ActionResult.fail(s, "Already built.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M.");
        s.player().treasury -= cost;
        s.propagandaRadioBuilt = true;
        addNews(s, "Propaganda radio network operational. Broadcasting to neighbors.");
        return ActionResult.ok(s);
    }

    private static void tickPropagandaRadio(GameState s) {
        if (!s.propagandaRadioBuilt) return;
        // +2 relations with 5 nearest countries (by index proximity as approximation)
        int count = 0;
        for (String id : s.countries.keySet()) {
            if (id.equals(s.playerCountryId)) continue;
            if (count >= 5) break;
            s.relations.adjust(s.playerCountryId, id, +2);
            count++;
        }
        s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
    }

    // ===== Migration Waves =====

    private static void tickMigration(GameState s) {
        if (s.month - s.lastMigrationMonth < 12) return;
        if (s.month < 12) return;
        s.lastMigrationMonth = s.month;
        CountryState p = s.player();
        // Pull score: economy + liberties + healthcare
        int pullScore = 0;
        if (p.gdp > 2_000_000_000L) pullScore += 2;
        if (s.civilLiberties > 60) pullScore += 2;
        if (s.healthcareRating > 50) pullScore += 2;
        if (s.educationIndex > 50) pullScore += 1;
        // Push score (reasons to leave)
        int pushScore = 0;
        if (p.approval < 30) pushScore += 2;
        if (s.corruption > 60) pushScore += 2;
        if (s.pollution > 60) pushScore += 1;
        if (s.conscriptionActive) pushScore += 1;

        int net = pullScore - pushScore;
        if (net > 0) {
            long migrants = net * 200_000L;
            s.playerPopulation += migrants;
            s.educationIndex = clamp(s.educationIndex + net, 0, 100);
            addNews(s, "Migration wave: +" + (migrants / 1000) + "K skilled immigrants (+education).");
        } else if (net < 0) {
            long emigrants = Math.abs(net) * 150_000L;
            s.playerPopulation = Math.max(1_000_000, s.playerPopulation - emigrants);
            s.educationIndex = clamp(s.educationIndex + net, 0, 100);
            addNews(s, "Brain drain: " + (emigrants / 1000) + "K citizens emigrated (-education).");
        }
    }

    // ===== Cabinet Reshuffle =====

    public static ActionResult cabinetReshuffle(GameState s) {
        if (s.month - s.lastReshuffleMonth < 48) {
            return ActionResult.fail(s, "Cooldown: " + (48 - (s.month - s.lastReshuffleMonth)) + " months.");
        }
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M.");
        s.player().treasury -= cost;
        s.advisors.clear();
        s.lastReshuffleMonth = s.month;
        s.player().approval = clamp(s.player().approval + 5, 0, 100);
        addNews(s, "Cabinet reshuffled. All ministers dismissed — fresh start (+5 approval). Hire new ones.");
        return ActionResult.ok(s);
    }

    // ===== Public Opinion Polls =====

    private static void tickPolls(GameState s) {
        if (s.month % 6 != 0 || s.month == 0) return;
        // Already polled this month?
        for (OpinionPoll p : s.polls) if (p.month == s.month) return;

        FactionApproval f = s.factions;
        String weakest;
        String demand;
        int min = Math.min(Math.min(f.workers, f.business), Math.min(f.military, f.intellectuals));
        if (min == f.workers) {
            weakest = "Workers";
            demand = s.healthcareRating < 50 ? "Build more hospitals" : "Raise wages (lower taxes)";
        } else if (min == f.business) {
            weakest = "Business";
            demand = s.marketIndex < 900 ? "Stabilize the markets" : "Reduce regulation (lower interest rate)";
        } else if (min == f.military) {
            weakest = "Military";
            demand = s.player().military < 500 ? "Build military bases" : "Declare show of force";
        } else {
            weakest = "Intellectuals";
            demand = s.educationIndex < 50 ? "Build universities" : "Increase civil liberties";
        }
        s.polls.add(new OpinionPoll(s.month, weakest, demand));
        addNews(s, "POLL: " + weakest + " most dissatisfied — they demand: \"" + demand + "\"");
        // Keep only last 5 polls
        while (s.polls.size() > 5) s.polls.remove(0);
    }

    // ===== Weather =====

    private static void tickWeather(GameState s, Random rng) {
        if (s.climateEngineeringActive) { s.currentWeather = Weather.CLEAR; return; }
        // Roll new weather every 3 months (seasonal)
        if (s.month % 3 != 0) return;
        int quarter = (s.month % 12) / 3;  // 0=Q1, 1=Q2, 2=Q3, 3=Q4
        Weather[] pool;
        switch (quarter) {
            case 0: pool = new Weather[]{Weather.CLEAR, Weather.CLEAR, Weather.HARSH_WINTER, Weather.MONSOON}; break;
            case 2: pool = new Weather[]{Weather.CLEAR, Weather.CLEAR, Weather.HEATWAVE, Weather.DROUGHT}; break;
            case 3: pool = new Weather[]{Weather.CLEAR, Weather.HARSH_WINTER, Weather.CLEAR, Weather.CLEAR}; break;
            default: pool = new Weather[]{Weather.CLEAR, Weather.CLEAR, Weather.CLEAR, Weather.MONSOON}; break;
        }
        Weather prev = s.currentWeather;
        s.currentWeather = pool[rng.nextInt(pool.length)];
        if (s.currentWeather != Weather.CLEAR && s.currentWeather != prev) {
            addNews(s, "Weather: " + s.currentWeather.label + " — expect disruptions.");
            s.player().military = Math.max(0, s.player().military + s.currentWeather.militaryDelta);
        }
        // GDP impact
        if (s.currentWeather.gdpPctDelta != 0) {
            long impact = s.player().gdp * s.currentWeather.gdpPctDelta / 1000;
            s.player().gdp = Math.max(0, s.player().gdp + impact);
        }
    }

    // ===== Political Parties =====

    private static void tickParties(GameState s, Random rng) {
        FactionApproval f = s.factions;
        for (PoliticalParty p : s.parties) {
            int delta = 0;
            switch (p.name) {
                case "Nationalists":
                    if (f.military < 40) delta += 2;
                    if (s.wars.isEmpty() && f.military < 60) delta += 1;
                    if (s.conscriptionActive) delta -= 1;
                    break;
                case "Progressives":
                    if (f.workers < 40) delta += 2;
                    if (s.civilLiberties < 40) delta += 2;
                    if (s.healthcareRating > 60) delta -= 1;
                    break;
                case "Greens":
                    if (s.pollution > 40) delta += 2;
                    if (s.pollution < 20) delta -= 2;
                    break;
            }
            // General: high approval weakens opposition
            if (s.player().approval > 70) delta -= 1;
            p.power = clamp(p.power + delta, 0, 100);
            // At 70+ power, force a concession event
            if (p.power >= 70 && rng.nextInt(100) < 20) {
                GameEvent ev = new GameEvent();
                ev.id = "party-" + p.name + "-" + s.month;
                ev.kind = EventKind.PROTEST;
                ev.title = p.name + " Demand Concessions";
                ev.body = "The " + p.name + " party, now at " + p.power + "% power, demands policy changes.";
                ev.choices.add(new EventChoice("Concede (costs $2M)").treasury(-2_000_000).approval(3));
                ev.choices.add(new EventChoice("Refuse and suppress").approval(-5).military(5));
                ev.month = s.month;
                s.pendingEvents.add(ev);
                p.power -= 15;
            }
        }
    }

    public static ActionResult placateParty(GameState s, String partyName) {
        PoliticalParty found = null;
        for (PoliticalParty p : s.parties) if (p.name.equals(partyName)) { found = p; break; }
        if (found == null) return ActionResult.fail(s, "Unknown party.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1.5M.");
        s.player().treasury -= cost;
        found.power = clamp(found.power - 20, 0, 100);
        addNews(s, "Placated " + partyName + " with $1.5M — power reduced by 20.");
        return ActionResult.ok(s);
    }

    // ===== Trade Blocs =====

    public static ActionResult formTradeBloc(GameState s, String blocName) {
        if (s.tradeBloc != null) return ActionResult.fail(s, "Already in a trade bloc.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M to form.");
        s.player().treasury -= cost;
        TradeBloc bloc = new TradeBloc(blocName, s.month);
        bloc.memberIds.add(s.playerCountryId);
        // Auto-invite allies
        for (Treaty t : s.treaties) {
            if (t.type == TreatyType.ALLIANCE && bloc.memberIds.size() < 5) {
                bloc.memberIds.add(t.withCountryId);
            }
        }
        s.tradeBloc = bloc;
        addNews(s, "Formed trade bloc '" + blocName + "' with " + bloc.memberIds.size() + " members.");
        return ActionResult.ok(s);
    }

    public static ActionResult leaveTradeBloc(GameState s) {
        if (s.tradeBloc == null) return ActionResult.fail(s, "Not in a trade bloc.");
        addNews(s, "Left trade bloc '" + s.tradeBloc.name + "'.");
        s.tradeBloc = null;
        return ActionResult.ok(s);
    }

    private static void tickTradeBloc(GameState s) {
        if (s.tradeBloc == null) return;
        // Membership cost: ~$83K/mo ($1M/year)
        s.player().treasury -= 83_000L;
        // Bonus: trade route income +15% already applied in tickAirlineRoutes implicitly via member count
    }

    // ===== Infrastructure Decay =====

    private static void tickInfraDecay(GameState s, Random rng) {
        if (!s.decaySystemActive) return;
        if (s.maintenanceFundActive) return; // maintenance fund prevents all decay
        CountryState p = s.player();
        for (Building b : p.buildings) {
            if (!b.active) continue;
            int age = s.month - b.completedMonth;
            if (age > 60 && rng.nextInt(100) < 5) {
                b.active = false;
                addNews(s, b.type.displayName + " has degraded and gone offline (age " + age + "mo). Repair needed.");
            }
        }
        // Weather can accelerate decay
        if (s.currentWeather != Weather.CLEAR) {
            for (Building b : p.buildings) {
                if (!b.active) continue;
                int age = s.month - b.completedMonth;
                if (age > 40 && rng.nextInt(100) < 3) {
                    b.active = false;
                    addNews(s, b.type.displayName + " damaged by " + s.currentWeather.label + ".");
                }
            }
        }
    }

    public static ActionResult repairBuilding(GameState s, int buildingIndex) {
        CountryState p = s.player();
        if (buildingIndex < 0 || buildingIndex >= p.buildings.size()) return ActionResult.fail(s, "Invalid index.");
        Building b = p.buildings.get(buildingIndex);
        if (b.active) return ActionResult.fail(s, "Already operational.");
        long cost = b.type.cost / 3;
        if (p.treasury < cost) return ActionResult.fail(s, "Need " + (cost / 1_000_000) + "M to repair.");
        p.treasury -= cost;
        b.active = true;
        b.completedMonth = s.month;  // reset age
        addNews(s, "Repaired " + b.type.displayName + " for $" + (cost / 1_000_000) + "M.");
        return ActionResult.ok(s);
    }

    // ===== Legacy Projects =====

    public static ActionResult startLegacyProject(GameState s, LegacyProject project) {
        if (s.legacyProjectType != null) return ActionResult.fail(s, "Legacy project already chosen.");
        if (s.player().treasury < project.cost) return ActionResult.fail(s, "Need " + (project.cost / 1_000_000) + "M.");
        s.player().treasury -= project.cost;
        s.legacyProjectType = project;
        s.legacyProjectFinishMonth = s.month + project.months;
        addNews(s, "Legacy project started: " + project.label + " (completes in " + project.months + " months).");
        return ActionResult.ok(s);
    }

    private static void tickLegacyProject(GameState s) {
        if (s.legacyProjectType == null || s.legacyProjectComplete) return;
        if (s.month < s.legacyProjectFinishMonth) return;
        s.legacyProjectComplete = true;
        CountryState p = s.player();
        LegacyProject lp = s.legacyProjectType;
        addNews(s, "LEGACY PROJECT COMPLETE: " + lp.label + "!");
        switch (lp) {
            case GREAT_WALL:
                p.military += 200;
                break;
            case NATIONAL_RAILWAY:
                p.gdp += 2_000_000;
                break;
            case DIGITAL_NATION:
                s.educationIndex = clamp(s.educationIndex + 30, 0, 100);
                break;
            case GREEN_REVOLUTION:
                s.pollution = 0;
                p.approval = clamp(p.approval + 10, 0, 100);
                break;
        }
        p.approval = clamp(p.approval + 15, 0, 100);
    }

    // ===== Diplomatic Immunity =====

    public static ActionResult toggleDiplomaticImmunity(GameState s) {
        s.diplomaticImmunityGranted = !s.diplomaticImmunityGranted;
        if (s.diplomaticImmunityGranted) {
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, +5);
            }
            addNews(s, "Diplomatic immunity GRANTED to foreign diplomats. +5 relations with all.");
        } else {
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, -15);
            }
            addNews(s, "Diplomatic immunity REVOKED. -15 relations with all. Enemy spies vulnerable.");
        }
        return ActionResult.ok(s);
    }

    private static void tickDiplomaticImmunity(GameState s) {
        // Passive benefit: while granted and not at war, small monthly relation boost
        if (!s.diplomaticImmunityGranted || !s.wars.isEmpty()) return;
        if (s.month % 6 == 0) {
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, +1);
            }
        }
    }

    // ===== Cyber Attacks =====

    public static ActionResult cyberAttack(GameState s, String targetId, CyberOp op) {
        CountryState p = s.player();
        if (!p.researched.contains("cyber_warfare")) return ActionResult.fail(s, "Requires Cyber Warfare tech.");
        if (p.treasury < op.cost) return ActionResult.fail(s, "Need $" + (op.cost / 1_000_000) + "M.");
        Integer lastAttack = s.cyberCooldowns.get(targetId);
        if (lastAttack != null && s.month - lastAttack < 3) {
            return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - lastAttack)) + " months left.");
        }
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown target.");
        p.treasury -= op.cost;
        s.cyberCooldowns.put(targetId, s.month);
        String tname = target.country.name;
        boolean caught = new Random().nextInt(100) < 25;

        switch (op) {
            case DISRUPT_ECONOMY:
                target.gdp -= target.gdp / 20;
                addNews(s, "Cyber op disrupted " + tname + " economy (-5% GDP).");
                break;
            case STEAL_FUNDS:
                long stolen = Math.min(2_000_000, target.treasury / 5);
                target.treasury -= stolen;
                p.treasury += stolen;
                addNews(s, "Cyber op siphoned $" + (stolen / 1_000_000) + "M from " + tname + ".");
                break;
            case DISABLE_MILITARY:
                target.military = Math.max(0, target.military - 50);
                addNews(s, "Cyber op disabled " + tname + " military comms (-50 mil).");
                break;
        }
        if (caught) {
            s.relations.adjust(s.playerCountryId, targetId, -20);
            p.approval = clamp(p.approval - 2, 0, 100);
            addNews(s, tname + " traced the cyber attack — relations hit, approval -2.");
        }
        return ActionResult.ok(s);
    }

    // ===== Cultural Influence =====

    private static void tickCulturalInfluence(GameState s) {
        int delta = 0;
        CountryState p = s.player();
        for (Building b : p.buildings) {
            if (!b.active) continue;
            if (b.type == BuildingType.UNIVERSITY)   delta += 1;
            if (b.type == BuildingType.TOURISM_HUB)  delta += 1;
        }
        if (s.mediaOutlets > 3) delta += 1;
        if (s.civilLiberties > 60) delta += 1;
        if (!s.hostedWorldEvents.isEmpty()) delta += 1;
        if (s.educationIndex > 70) delta += 1;
        // Decay if no cultural infrastructure
        if (delta == 0 && s.culturalInfluence > 0) delta = -1;
        if (s.month % 2 == 0) {  // update every 2 months to reduce noise
            s.culturalInfluence = clamp(s.culturalInfluence + delta, 0, 100);
        }
    }

    // ===== Refugee Camps =====

    public static ActionResult buildRefugeeCamp(GameState s, String sourceCountryId) {
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M to build camp.");
        for (RefugeeCamp rc : s.refugeeCamps) {
            if (rc.sourceCountryId.equals(sourceCountryId)) return ActionResult.fail(s, "Camp already exists for this source.");
        }
        s.player().treasury -= cost;
        s.refugeeCamps.add(new RefugeeCamp(sourceCountryId, s.month));
        s.playerPopulation += 500_000;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        s.relations.adjust(s.playerCountryId, sourceCountryId, +10);
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, +3);
        }
        addNews(s, "Refugee camp built for displaced from " + sourceCountryId + ". +3 approval, +global relations.");
        return ActionResult.ok(s);
    }

    private static void tickRefugeeCamps(GameState s) {
        long totalUpkeep = 0;
        for (RefugeeCamp rc : s.refugeeCamps) totalUpkeep += rc.monthlyUpkeep;
        if (s.borderWallBuilt) totalUpkeep /= 2;
        s.player().treasury -= totalUpkeep;
    }

    // ===== Arms Deals =====

    public static ActionResult armsDeal(GameState s, String targetId) {
        int rel = s.relations.get(s.playerCountryId, targetId);
        if (rel <= 0) return ActionResult.fail(s, "Relations must be positive to sell arms.");
        Integer lastDeal = s.armsDealCooldowns.get(targetId);
        if (lastDeal != null && s.month - lastDeal < 12) {
            return ActionResult.fail(s, "Cooldown: " + (12 - (s.month - lastDeal)) + " months.");
        }
        CountryState p = s.player();
        if (p.military < 20) return ActionResult.fail(s, "Not enough military to spare.");
        p.military -= 20;
        p.treasury += 4_000_000;
        s.relations.adjust(s.playerCountryId, targetId, +10);
        CountryState target = s.countries.get(targetId);
        if (target != null) target.military += 20;
        s.armsDealCooldowns.put(targetId, s.month);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "Arms deal with " + name + ": -20 mil, +$4M, +10 relations.");
        return ActionResult.ok(s);
    }

    // ===== National Anthem =====

    public static ActionResult composeAnthem(GameState s, AnthemTheme theme) {
        if (s.anthemTheme != null) return ActionResult.fail(s, "Anthem already composed.");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K.");
        s.player().treasury -= cost;
        s.anthemTheme = theme;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "National anthem composed: " + theme.label + " theme. " + theme.description);
        return ActionResult.ok(s);
    }

    private static void tickAnthemBonus(GameState s) {
        if (s.anthemTheme == null) return;
        FactionApproval f = s.factions;
        switch (s.anthemTheme.factionBoosted) {
            case "military":      f.military      = clamp(f.military + 1, 0, 100); break;
            case "workers":       f.workers       = clamp(f.workers + 1, 0, 100); break;
            case "intellectuals": f.intellectuals = clamp(f.intellectuals + 1, 0, 100); break;
            case "business":      f.business      = clamp(f.business + 1, 0, 100); break;
        }
    }

    // ===== Secret Societies =====

    private static void maybeSecretSociety(GameState s, Random rng) {
        if (s.month < 24) return;
        if (s.secretSocietyEncounters >= 2) return;
        if (rng.nextInt(100) >= 3) return;
        // If betrayal is pending, trigger it instead of a new offer
        if (s.secretSocietyBetrayalPending) {
            s.secretSocietyBetrayalPending = false;
            s.player().treasury -= 5_000_000;
            s.corruption = clamp(s.corruption + 20, 0, 100);
            s.player().approval = clamp(s.player().approval - 8, 0, 100);
            addNews(s, "SECRET SOCIETY BETRAYAL: treasury looted, corruption surges.");
            return;
        }
        s.secretSocietyEncounters++;
        GameEvent ev = new GameEvent();
        ev.id = "secret-" + s.month;
        ev.kind = EventKind.SCANDAL;
        ev.title = "A Shadowy Offer";
        ev.body = "A secret society approaches you with an offer of power. They promise resources — but at what cost?";
        ev.choices.add(new EventChoice("Accept their gift").treasury(8_000_000).military(50).approval(-2));
        ev.choices.add(new EventChoice("Reject and expose them").approval(6));
        ev.month = s.month;
        s.pendingEvents.add(ev);
        // If they accept (detected by treasury gain next resolve), set betrayal flag
        // Simplified: set betrayal pending always on accept — resolved in resolveEvent
    }

    // ===== Military Branches =====

    private static void tickMilitaryBranches(GameState s) {
        CountryState p = s.player();
        MilitaryBranches b = s.branches;
        // Sync branches from buildings
        int army = 0, navy = 0, air = 0;
        for (Building bld : p.buildings) {
            if (!bld.active) continue;
            if (bld.type == BuildingType.MILITARY_BASE) army += 25;
            if (bld.type == BuildingType.NAVAL_BASE)    navy += 35;
            if (bld.type == BuildingType.RESEARCH_LAB && p.researched.contains("drone_swarms")) air += 20;
            if (bld.type == BuildingType.SPACE_CENTER)  air += 10;
        }
        if (s.conscriptionActive) army += 60;
        b.army = army;
        b.navy = navy;
        b.airForce = air;
        // Keep flat military in sync (max of old flat + combined branches)
        p.military = Math.max(p.military, b.combined());
    }

    // ===== Commodity Market =====

    private static void tickCommodityPrices(GameState s, Random rng) {
        for (Commodity c : Commodity.values()) {
            long base = c.basePrice;
            int swing = rng.nextInt(81) - 40;  // -40% to +40%
            long price = base + (base * swing / 100);
            s.commodities.prices.put(c.name(), Math.max(base / 3, price));
        }
    }

    private static void tickCommodityProduction(GameState s) {
        CountryState p = s.player();
        for (Building b : p.buildings) {
            if (!b.active) continue;
            if (b.type == BuildingType.OIL_REFINERY) s.commodities.add(Commodity.OIL, 2);
            if (b.type == BuildingType.GOLD_MINE)    s.commodities.add(Commodity.GOLD, 1);
        }
        for (com.millenium.presidentsim.domain.model.NaturalDeposit d : s.naturalDeposits) {
            if (d.name.contains("Oil") || d.name.contains("Gas")) s.commodities.add(Commodity.OIL, 1);
            if (d.name.contains("Gold"))      s.commodities.add(Commodity.GOLD, 1);
            if (d.name.contains("Rare") || d.name.contains("Lithium")) s.commodities.add(Commodity.RARE_EARTH, 1);
        }
    }

    public static ActionResult sellCommodity(GameState s, Commodity c, int units) {
        int have = s.commodities.get(c);
        if (units <= 0 || units > have) return ActionResult.fail(s, "Not enough stock (have " + have + ").");
        long price = s.commodities.price(c);
        long revenue = price * units;
        s.player().treasury += revenue;
        s.commodities.stock.put(c.name(), have - units);
        addNews(s, "Sold " + units + " " + c.label + " at $" + (price / 1000) + "K/unit = $" + (revenue / 1_000_000) + "M.");
        return ActionResult.ok(s);
    }

    public static ActionResult buyCommodity(GameState s, Commodity c, int units) {
        if (units <= 0) return ActionResult.fail(s, "Invalid quantity.");
        long price = s.commodities.price(c);
        long cost = price * units;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $" + (cost / 1_000_000) + "M.");
        s.player().treasury -= cost;
        s.commodities.add(c, units);
        addNews(s, "Bought " + units + " " + c.label + " at $" + (price / 1000) + "K/unit.");
        return ActionResult.ok(s);
    }

    // ===== Airline Routes =====

    private static void tickAirlineRoutes(GameState s) {
        CountryState p = s.player();
        int airlines = 0;
        for (Building b : p.buildings) if (b.active && b.type == BuildingType.AIRLINE) airlines++;
        int treaties = 0;
        for (Treaty t : s.treaties) {
            if (t.type == TreatyType.TRADE || t.type == TreatyType.OPEN_BORDERS) treaties++;
        }
        s.airlineRoutes = Math.min(airlines * 3, treaties);  // each airline supports 3 routes
        if (s.airlineRoutes > 0) {
            long routeIncome = s.airlineRoutes * 80_000L;
            p.treasury += routeIncome;
        }
    }

    // ===== Seasonal GDP =====

    private static void tickSeasonalGdp(GameState s) {
        int quarter = ((s.month % 12) / 3);  // 0=Q1, 1=Q2, 2=Q3, 3=Q4
        CountryState p = s.player();
        switch (quarter) {
            case 0: // Q1 slow
                p.gdp -= p.gdp / 500;  // slight contraction
                break;
            case 2: // Q3 boom
                p.gdp += p.gdp / 400;  // bonus growth
                break;
            case 3: // Q4 spending surge
                p.treasury += p.gdp / 300;  // holiday consumer tax boost
                break;
            default: break; // Q2 normal — no modifier
        }
    }

    // ===== Faction Approval =====

    private static void tickFactions(GameState s) {
        FactionApproval f = s.factions;
        CountryState p = s.player();
        // Drift toward overall approval slowly
        int overall = p.approval;
        f.workers      += (overall - f.workers) / 10;
        f.business     += (overall - f.business) / 10;
        f.military     += (overall - f.military) / 10;
        f.intellectuals += (overall - f.intellectuals) / 10;

        // Specific modifiers per faction
        if (s.conscriptionActive) { f.military += 2; f.workers -= 1; }
        if (s.stateMediaOn) f.intellectuals -= 2;
        if (s.educationIndex > 60) f.intellectuals += 1;
        if (s.healthcareRating > 50) f.workers += 1;
        if (s.marketIndex > 1200) f.business += 1;
        if (!s.wars.isEmpty()) { f.military += 1; f.workers -= 1; }
        for (Building b : p.buildings) {
            if (!b.active) continue;
            if (b.type == BuildingType.TOURISM_HUB || b.type == BuildingType.AIRLINE) { f.business += 1; break; }
        }

        // Clamp
        f.workers       = clamp(f.workers, 0, 100);
        f.business      = clamp(f.business, 0, 100);
        f.military      = clamp(f.military, 0, 100);
        f.intellectuals = clamp(f.intellectuals, 0, 100);

        // Faction below 20% triggers unrest
        if (f.workers < 20 || f.business < 20 || f.military < 20 || f.intellectuals < 20) {
            p.approval = clamp(p.approval - 2, 0, 100);
        }
        // Sync overall approval from faction average
        p.approval = clamp(f.overall(), 0, 100);
    }

    // ===== Intel Reports =====

    private static void expireIntelReports(GameState s) {
        s.intelReports.removeIf(r -> r.isExpired(s.month));
    }

    // ===== Media Empire =====

    private static void tickMediaEmpire(GameState s) {
        int outlets = s.mediaOutlets;
        if (outlets == 0) { s.mediaPower = 0; return; }
        // Upkeep: 50K per outlet
        s.player().treasury -= outlets * 50_000L;
        // Media power grows from outlets, reduced by high civil liberties
        int power = outlets * 15;
        if (s.civilLiberties > 70) power -= (s.civilLiberties - 70) / 3;
        s.mediaPower = clamp(power, 0, 100);
    }

    public static ActionResult buyMediaOutlet(GameState s) {
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M to acquire outlet.");
        if (s.mediaOutlets >= 6) return ActionResult.fail(s, "Maximum 6 outlets.");
        s.player().treasury -= cost;
        s.mediaOutlets++;
        addNews(s, "Acquired media outlet #" + s.mediaOutlets + ".");
        return ActionResult.ok(s);
    }

    // ===== Foreign Aid =====

    public static ActionResult sendForeignAid(GameState s, String targetId) {
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M for foreign aid.");
        Integer lastAid = s.foreignAidCooldowns.get(targetId);
        if (lastAid != null && s.month - lastAid < 6) {
            return ActionResult.fail(s, "Recently aided (6-month cooldown).");
        }
        s.player().treasury -= cost;
        s.relations.adjust(s.playerCountryId, targetId, 25);
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        s.foreignAidCooldowns.put(targetId, s.month);
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "Sent $3M foreign aid to " + name + " (+25 relations, +3 approval).");
        return ActionResult.ok(s);
    }

    // ===== Covert Regime Change =====

    public static ActionResult covertRegimeChange(GameState s, String targetId) {
        if (s.regimeChangesAttempted.contains(targetId)) {
            return ActionResult.fail(s, "Already attempted regime change on this target.");
        }
        CountryState p = s.player();
        if (!hasBuilding(p, BuildingType.INTEL_AGENCY)) return ActionResult.fail(s, "Requires Intelligence HQ.");
        if (!s.advisors.contains(AdvisorType.SPYMASTER)) return ActionResult.fail(s, "Requires Spymaster in cabinet.");
        long cost = 8_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $8M for operation.");
        p.treasury -= cost;
        s.regimeChangesAttempted.add(targetId);
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;

        // 40% success, +15% if cyber_warfare
        int chance = 40 + (p.researched.contains("cyber_warfare") ? 15 : 0);
        boolean success = new Random().nextInt(100) < chance;

        if (success) {
            s.relations.set(s.playerCountryId, targetId, 40);
            if (target != null) target.military = Math.max(50, target.military - 200);
            addNews(s, "Covert regime change in " + name + " SUCCEEDED. New friendly government installed.");
            p.approval = clamp(p.approval + 5, 0, 100);
        } else {
            s.relations.adjust(s.playerCountryId, targetId, -40);
            // Global condemnation
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId) && !id.equals(targetId)) {
                    s.relations.adjust(s.playerCountryId, id, -10);
                }
            }
            p.approval = clamp(p.approval - 8, 0, 100);
            addNews(s, "Covert regime change in " + name + " FAILED. Global condemnation.");
        }
        return ActionResult.ok(s);
    }

    // ===== National Holidays =====

    public static ActionResult declareHoliday(GameState s, HolidayType type) {
        if (s.holidays.contains(type.name())) return ActionResult.fail(s, "Already declared.");
        if (s.holidays.size() >= 2) return ActionResult.fail(s, "Maximum 2 national holidays.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M.");
        s.player().treasury -= cost;
        s.holidays.add(type.name());
        s.player().approval = clamp(s.player().approval + 5, 0, 100);
        s.player().gdp += 500_000;  // consumer spending boost
        addNews(s, "Declared national holiday: " + type.label + "! +5 approval, +$500K GDP.");
        return ActionResult.ok(s);
    }

    // ===== Debt Restructuring =====

    public static ActionResult restructureDebt(GameState s) {
        if (s.creditRating.ordinal() < CreditRating.BB.ordinal()) {
            return ActionResult.fail(s, "Only available at credit rating BB or worse.");
        }
        if (s.loans.isEmpty()) return ActionResult.fail(s, "No loans to restructure.");
        if (s.month - s.lastRestructureMonth < 48) {
            return ActionResult.fail(s, "Cooldown: " + (48 - (s.month - s.lastRestructureMonth)) + " months left.");
        }
        for (Loan l : s.loans) {
            l.termMonths = (l.termMonths * 150) / 100;  // extend by 50%
        }
        s.lastRestructureMonth = s.month;
        addNews(s, "Debt restructured: all loan terms extended 50%. Monthly payments reduced.");
        return ActionResult.ok(s);
    }

    // ===== Diplomatic State Visit =====

    public static ActionResult diplomaticVisit(GameState s, String targetId) {
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K for visit.");
        if (s.month - s.lastVisitMonth < 1) return ActionResult.fail(s, "Already visited this month.");
        s.player().treasury -= cost;
        s.lastVisitMonth = s.month;
        int boost = 12 + (s.advisors.contains(AdvisorType.FOREIGN) ? 6 : 0);
        s.relations.adjust(s.playerCountryId, targetId, boost);
        s.player().approval = clamp(s.player().approval + 2, 0, 100);
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "State visit to " + name + " (+" + boost + " relations, +2 approval).");
        return ActionResult.ok(s);
    }

    // ===== Diaspora =====

    private static void tickDiaspora(GameState s) {
        CountryState p = s.player();
        // Grows from airlines + open-borders treaties
        int airlines = 0;
        for (Building b : p.buildings) if (b.active && b.type == BuildingType.AIRLINE) airlines++;
        int openBorders = 0;
        for (Treaty t : s.treaties) if (t.type == TreatyType.OPEN_BORDERS) openBorders++;
        long growth = (airlines + openBorders) * 20_000L;
        // High civil liberties causes brain drain (diaspora grows faster)
        if (s.civilLiberties < 30) growth += 10_000L;  // people flee low-liberty states
        s.diasporaSize += growth;
        // Remittances: diaspora sends money home
        s.diasporaRemittances = s.diasporaSize / 100;  // $1 per 100 diaspora members per month
        p.treasury += s.diasporaRemittances;
    }

    // ===== Black Market =====

    private static void tickBlackMarket(GameState s, Random rng) {
        // Activates when corruption > 40
        if (s.corruption > 40 && !s.blackMarketActive) {
            s.blackMarketActive = true;
            addNews(s, "A black market has emerged in the shadows.");
        } else if (s.corruption <= 20 && s.blackMarketActive) {
            s.blackMarketActive = false;
            s.blackMarketIncome = 0;
            addNews(s, "Black market has collapsed — too little corruption to sustain it.");
            return;
        }
        if (!s.blackMarketActive) return;
        long income = (long) s.corruption * 30_000L;
        s.blackMarketIncome = income;
        s.player().treasury += income;
        // But it erodes education and approval
        if (rng.nextInt(100) < 20) {
            s.educationIndex = clamp(s.educationIndex - 1, 0, 100);
        }
        if (rng.nextInt(100) < 15) {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
        }
    }

    public static ActionResult raidBlackMarket(GameState s) {
        if (!s.blackMarketActive) return ActionResult.fail(s, "No active black market.");
        int milCost = 30;
        if (s.player().military < milCost) return ActionResult.fail(s, "Need 30 military to raid.");
        s.player().military -= milCost;
        s.corruption = clamp(s.corruption - 15, 0, 100);
        if (s.corruption <= 20) {
            s.blackMarketActive = false;
            s.blackMarketIncome = 0;
            addNews(s, "Black market raided and destroyed. Corruption -15.");
        } else {
            addNews(s, "Black market raided. Corruption -15, but it persists.");
        }
        return ActionResult.ok(s);
    }

    // ===== Constitutional Amendments =====

    public static ActionResult passAmendment(GameState s, Amendment amend) {
        if (s.amendments.contains(amend.name())) return ActionResult.fail(s, "Already passed.");
        if (s.amendments.size() >= 3) return ActionResult.fail(s, "Maximum 3 amendments per game.");
        CountryState p = s.player();
        s.amendments.add(amend.name());
        p.approval = clamp(p.approval + amend.approvalDelta, 0, 100);
        if (amend.relationDeltaAll != 0) {
            for (String id : s.countries.keySet()) {
                if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, amend.relationDeltaAll);
            }
        }
        // Apply specific effects
        switch (amend) {
            case FREE_HEALTHCARE:
                s.healthcareRating = clamp(s.healthcareRating + 30, 0, 100);
                break;
            case MANDATORY_EDUCATION:
                s.educationIndex = clamp(s.educationIndex + 20, 0, 100);
                break;
            case MILITARY_DRAFT:
                p.military += 200;
                break;
            case FREEDOM_OF_PRESS:
                s.civilLiberties = clamp(s.civilLiberties + 20, 0, 100);
                s.corruption = clamp(s.corruption - 10, 0, 100);
                s.stateMediaOn = false;
                break;
            case ABOLISH_TERM_LIMITS:
                // Effect is checked in election — 20-year cap still fires but not as loss
                break;
        }
        addNews(s, "Constitutional amendment passed: " + amend.title);
        return ActionResult.ok(s);
    }

    // ===== Credit Rating =====

    private static void tickCreditRating(GameState s) {
        // Compute based on debt ratio, inflation, GDP growth
        long totalDebt = 0;
        for (Loan l : s.loans) totalDebt += l.remainingPrincipal;
        long gdp = s.player().gdp;
        double debtRatio = gdp > 0 ? (double) totalDebt / gdp : 10;
        int score = 100;
        score -= (int) (debtRatio * 50);          // high debt hurts
        score -= s.inflation;                     // inflation hurts
        score += s.player().approval / 5;         // stability helps
        if (s.player().treasury > 0) score += 10; // positive treasury helps
        // Map score to rating
        CreditRating rating;
        if (score >= 90)      rating = CreditRating.AAA;
        else if (score >= 75) rating = CreditRating.AA;
        else if (score >= 60) rating = CreditRating.A;
        else if (score >= 45) rating = CreditRating.BBB;
        else if (score >= 30) rating = CreditRating.BB;
        else if (score >= 15) rating = CreditRating.B;
        else                  rating = CreditRating.D;
        if (s.creditRating != rating) {
            if (rating.ordinal() > s.creditRating.ordinal()) {
                addNews(s, "Credit rating DOWNGRADED to " + rating.label + ".");
            } else {
                addNews(s, "Credit rating upgraded to " + rating.label + ".");
            }
            s.creditRating = rating;
        }
    }

    // ===== Civil Liberties =====

    private static void tickCivilLiberties(GameState s) {
        int delta = 0;
        // Ideology baseline shift
        if (s.ideology == Ideology.DEMOCRACY) delta += 1;
        if (s.ideology == Ideology.AUTOCRACY) delta -= 1;
        // State media lowers liberty
        if (s.stateMediaOn) delta -= 1;
        // Conscription lowers
        if (s.conscriptionActive) delta -= 1;
        // Freedom of Press amendment
        if (s.amendments.contains(Amendment.FREEDOM_OF_PRESS.name())) delta += 1;
        // Apply every 3 months to avoid spam
        if (s.month % 3 == 0) {
            s.civilLiberties = clamp(s.civilLiberties + delta, 0, 100);
        }
        // High liberty = education boost
        if (s.civilLiberties > 70) {
            s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
        }
    }

    // ===== Natural Deposits =====

    private static void tickNaturalDeposits(GameState s) {
        long totalDepositGdp = 0;
        for (NaturalDeposit d : s.naturalDeposits) totalDepositGdp += d.monthlyGdp;
        if (totalDepositGdp > 0) s.player().gdp += totalDepositGdp / 12;
    }

    private static void maybeDiscoverResource(GameState s, Random rng) {
        // 2% chance per turn, max 5 deposits
        if (s.naturalDeposits.size() >= 5) return;
        if (rng.nextInt(100) >= 2) return;
        String[] names = {"Offshore Oil Field", "Gold Vein", "Rare Earth Deposit",
                          "Natural Gas Reserve", "Diamond Pipe", "Lithium Basin"};
        long[] gdps = {400_000L, 350_000L, 500_000L, 300_000L, 450_000L, 550_000L};
        int idx = rng.nextInt(names.length);
        NaturalDeposit d = new NaturalDeposit(names[idx], gdps[idx], s.month);
        s.naturalDeposits.add(d);
        s.player().gdp += gdps[idx];
        addNews(s, "Geologists discovered: " + names[idx] + " (+$" + (gdps[idx] / 1000) + "K GDP/yr)!");
        // May spark dispute with neighbor
        if (rng.nextInt(100) < 30) {
            List<String> ids = new ArrayList<>(s.countries.keySet());
            ids.remove(s.playerCountryId);
            if (!ids.isEmpty()) {
                String rival = ids.get(rng.nextInt(ids.size()));
                s.relations.adjust(s.playerCountryId, rival, -15);
                CountryState r = s.countries.get(rival);
                addNews(s, (r != null ? r.country.name : rival) + " disputes our claim to the " + names[idx] + ".");
            }
        }
    }

    // ===== Tourism =====

    private static void tickTourism(GameState s) {
        CountryState p = s.player();
        int hubs = 0;
        for (Building b : p.buildings) if (b.active && b.type == BuildingType.TOURISM_HUB) hubs++;
        if (hubs == 0) { s.monthlyTourismRevenue = 0; return; }
        int friendlyCount = 0;
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId) && s.relations.get(s.playerCountryId, id) > 20) friendlyCount++;
        }
        long base = hubs * 150_000L + s.heritageSiteCount * 100_000L;
        long bonus = friendlyCount * 50_000L;
        long pollutionPenalty = s.pollution > 40 ? (s.pollution - 40) * 10_000L : 0;
        s.monthlyTourismRevenue = Math.max(0, base + bonus - pollutionPenalty);
        if (s.tourismCampaignActive) s.monthlyTourismRevenue = s.monthlyTourismRevenue * 3 / 2;
        p.treasury += s.monthlyTourismRevenue;
    }

    // ===== Education =====

    private static void tickEducation(GameState s) {
        CountryState p = s.player();
        int unis = 0;
        for (Building b : p.buildings) if (b.active && b.type == BuildingType.UNIVERSITY) unis++;
        int delta = unis; // +1 per university per month
        if (s.ideology == Ideology.TECHNOCRACY) delta += 1;
        // Natural cap & decay
        if (s.educationIndex >= 100) delta = 0;
        else if (unis == 0 && s.educationIndex > 0) delta = -1;
        s.educationIndex = clamp(s.educationIndex + delta, 0, 100);
        // Education bonus: GDP micro-boost
        if (s.educationIndex > 50) p.gdp += (long)(s.educationIndex - 50) * 5_000L;
    }

    // ===== Healthcare =====

    private static void tickHealthcare(GameState s) {
        CountryState p = s.player();
        int hospitals = 0;
        for (Building b : p.buildings) if (b.active && b.type == BuildingType.HOSPITAL) hospitals++;
        int delta = hospitals;
        if (p.researched.contains("adv_medicine")) delta += 2;
        if (p.researched.contains("biotech")) delta += 2;
        if (hospitals == 0 && s.healthcareRating > 0) delta = -1;
        s.healthcareRating = clamp(s.healthcareRating + delta, 0, 100);
        // Healthcare > 60: approval drifts +1
        if (s.healthcareRating > 60) p.approval = clamp(p.approval + 1, 0, 100);
    }

    // ===== Rebellion =====

    private static void tickRebellion(GameState s, Random rng) {
        CountryState p = s.player();
        // Spawn conditions: approval < 30, corruption > 50, conscription ON
        if (s.activeRebellion == null) {
            int rebelChance = s.surveillanceActive ? 7 : 15;  // surveillance halves chance
            if (p.approval < 30 && s.corruption > 50 && s.conscriptionActive && rng.nextInt(100) < rebelChance) {
                s.activeRebellion = new Rebellion(s.month);
                addNews(s, "REBELLION: armed insurgents have risen against the government!");
            }
            return;
        }
        // Rebellion grows (border wall slows it)
        int rebelGrowth = s.borderWallBuilt ? 3 : 5;
        s.activeRebellion.strength = clamp(s.activeRebellion.strength + rebelGrowth, 0, 100);
        addNews(s, "Rebellion strength: " + s.activeRebellion.strength + "/100");
        // If unaddressed for too long, permanent GDP loss
        if (s.activeRebellion.strength >= 80) {
            long gdpLoss = p.gdp / 10;
            p.gdp = Math.max(0, p.gdp - gdpLoss);
            addNews(s, "Rebels seize a province — permanent GDP loss (" + (gdpLoss / 1_000_000) + "M).");
            s.activeRebellion = null;  // rebellion ends after damage
            p.approval = clamp(p.approval - 10, 0, 100);
        }
    }

    public static ActionResult suppressRebellion(GameState s) {
        if (s.activeRebellion == null) return ActionResult.fail(s, "No active rebellion.");
        CountryState p = s.player();
        long cost = 3_000_000L;
        int milCost = 50;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $3M for military operation.");
        if (p.military < milCost) return ActionResult.fail(s, "Need 50 military to suppress.");
        p.treasury -= cost;
        p.military -= milCost;
        int reduction = 30 + (p.military > 400 ? 20 : 0) + (s.nationalGuardActive ? 30 : 0);
        s.activeRebellion.strength -= reduction;
        if (s.activeRebellion.strength <= 0) {
            s.activeRebellion = null;
            addNews(s, "Rebellion crushed. Order restored.");
            p.approval = clamp(p.approval + 5, 0, 100);
        } else {
            addNews(s, "Suppression operation: rebel strength -" + reduction + ".");
        }
        return ActionResult.ok(s);
    }

    // ===== UN Security Council Seat =====

    private static void tickUNSeat(GameState s) {
        if (s.hasUNSeat) return;  // already earned
        // Eligibility: hosted 5+ summits + avg relations > 20
        int playerSummits = 0;
        for (Summit summit : s.summits) if (summit.hostId.equals(s.playerCountryId)) playerSummits++;
        if (playerSummits < 5) return;
        long relSum = 0;
        int count = 0;
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) {
                relSum += s.relations.get(s.playerCountryId, id);
                count++;
            }
        }
        int avg = count == 0 ? 0 : (int) (relSum / count);
        if (avg >= 20) {
            s.hasUNSeat = true;
            addNews(s, "Elected to the UN Security Council! Veto power unlocked.");
        }
    }

    // ===== Multilateral Embargo =====

    public static ActionResult declareMultiEmbargo(GameState s, String targetId) {
        if (targetId.equals(s.playerCountryId)) return ActionResult.fail(s, "Cannot embargo self.");
        if (s.multiEmbargoes.contains(targetId)) return ActionResult.fail(s, "Already under multilateral embargo.");
        // Count allies willing to join
        int joiners = 0;
        for (Treaty t : s.treaties) {
            if (t.type == TreatyType.ALLIANCE && !t.withCountryId.equals(targetId)) joiners++;
        }
        if (joiners == 0) return ActionResult.fail(s, "Need at least one ally (Alliance treaty) to form multilateral embargo.");
        s.multiEmbargoes.add(targetId);
        s.relations.adjust(s.playerCountryId, targetId, -30);
        CountryState target = s.countries.get(targetId);
        String name = target != null ? target.country.name : targetId;
        addNews(s, "Multilateral embargo on " + name + " (" + joiners + " allies joined).");
        return ActionResult.ok(s);
    }

    public static ActionResult liftMultiEmbargo(GameState s, String targetId) {
        if (!s.multiEmbargoes.remove(targetId)) return ActionResult.fail(s, "No embargo to lift.");
        s.relations.adjust(s.playerCountryId, targetId, +15);
        addNews(s, "Lifted multilateral embargo.");
        return ActionResult.ok(s);
    }

    private static void tickMultiEmbargo(GameState s) {
        if (s.multiEmbargoes.isEmpty()) return;
        int allyCount = 0;
        for (Treaty t : s.treaties) if (t.type == TreatyType.ALLIANCE) allyCount++;
        for (String targetId : s.multiEmbargoes) {
            CountryState target = s.countries.get(targetId);
            if (target == null) continue;
            // Base drain × (1 + allies) — multilateral amplification
            long drain = 250_000L * (1 + allyCount);
            target.gdp = Math.max(0, target.gdp - drain);
            s.player().gdp = Math.max(0, s.player().gdp - 80_000L);  // small self-cost
        }
    }

    // ===== Population =====

    private static void tickPopulation(GameState s) {
        long pop = s.playerPopulation;
        CountryState p = s.player();
        int hospitals = 0;
        for (Building b : p.buildings) if (b.active && b.type == BuildingType.HOSPITAL) hospitals++;
        long growth = (pop / 5000) + hospitals * 50_000L;  // base growth + hospital bonus
        // Wars reduce population
        if (!s.wars.isEmpty()) growth -= s.wars.size() * 200_000L;
        // High GDP boosts immigration slightly
        if (p.gdp > 2_000_000_000L) growth += 100_000L;
        s.playerPopulation = Math.max(1_000_000, pop + growth);
    }

    // ===== Inflation =====

    private static void tickInflation(GameState s) {
        int delta = 0;
        // Loans push inflation up
        if (!s.loans.isEmpty()) delta += s.loans.size();
        // Large treasury surplus pushes up (money supply)
        if (s.player().treasury > 100_000_000) delta += 1;
        // Propaganda pushes pushes up
        delta += s.propagandaPushesThisYear;
        // Interest rate policy fights it
        delta -= s.interestRatePolicy * 3;  // 0/3/6 reduction
        // Natural decay toward 0
        if (s.inflation > 0 && delta <= 0) delta = Math.min(delta, -1);
        s.inflation = clamp(s.inflation + delta, 0, 100);
    }

    public static ActionResult setInterestRate(GameState s, int level) {
        if (level < 0 || level > 2) return ActionResult.fail(s, "Invalid rate level.");
        s.interestRatePolicy = level;
        String[] labels = {"Low (growth-friendly)", "Normal", "High (anti-inflation)"};
        addNews(s, "Interest rate set to " + labels[level] + ".");
        return ActionResult.ok(s);
    }

    // ===== Corruption =====

    private static void tickCorruption(GameState s, Random rng) {
        int delta = 0;
        // Natural drift: +1 every 4 months
        if (s.month % 4 == 0) delta += 1;
        // Autocracy accelerates
        if (s.ideology == Ideology.AUTOCRACY) delta += 1;
        // Interior minister slows
        if (s.advisors.contains(AdvisorType.INTERIOR)) delta -= 1;
        s.corruption = clamp(s.corruption + delta, 0, 100);
        // High corruption randomly spawns extra scandal events
        if (s.corruption > 40 && rng.nextInt(100) < (s.corruption - 40) / 3) {
            GameEvent ev = new GameEvent();
            ev.id = "corr-" + s.month;
            ev.kind = EventKind.SCANDAL;
            ev.title = "Corruption Exposed";
            ev.body = "Leaked documents reveal embezzlement in your administration.";
            ev.choices.add(new EventChoice("Fire and prosecute").approval(4).treasury(-500_000));
            ev.choices.add(new EventChoice("Deny and deflect").approval(-6));
            ev.month = s.month;
            s.pendingEvents.add(ev);
        }
    }

    public static ActionResult antiCorruptionDrive(GameState s) {
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M for anti-corruption drive.");
        s.player().treasury -= cost;
        int reduction = Math.min(20, s.corruption);
        s.corruption -= reduction;
        s.player().approval = clamp(s.player().approval - 3, 0, 100); // short-term pain
        addNews(s, "Anti-corruption drive: corruption -" + reduction + " (cost $2M, -3 approval).");
        return ActionResult.ok(s);
    }

    // ===== Conscription =====

    private static void tickConscription(GameState s) {
        if (!s.conscriptionActive) return;
        CountryState p = s.player();
        p.approval = clamp(p.approval - 3, 0, 100);
    }

    public static ActionResult toggleConscription(GameState s) {
        s.conscriptionActive = !s.conscriptionActive;
        if (s.conscriptionActive) {
            s.player().military += 100;
            addNews(s, "Conscription ACTIVATED — +100 military, but -3 approval/mo.");
        } else {
            s.player().military = Math.max(0, s.player().military - 50);
            addNews(s, "Conscription ended — demobilized 50 military.");
        }
        return ActionResult.ok(s);
    }

    // ===== Space race =====

    private static void tickSpaceRace(GameState s) {
        if (s.activeSpaceMission == null) return;
        if (s.activeSpaceMission.finishOnMonth <= s.month) {
            SpaceMilestone m = s.activeSpaceMission.milestone;
            s.spaceMilestonesCompleted.add(m.name());
            s.player().approval = clamp(s.player().approval + m.approvalBoost, 0, 100);
            s.player().gdp += m.gdpBoost;
            s.activeSpaceMission = null;
            addNews(s, "SPACE: " + m.label + " achieved! +" + m.approvalBoost + "% approval.");
        }
    }

    public static ActionResult launchSpaceMission(GameState s, SpaceMilestone milestone) {
        if (!s.player().researched.contains("space_program")) {
            return ActionResult.fail(s, "Requires Space Program tech.");
        }
        boolean hasCenter = hasBuilding(s.player(), BuildingType.SPACE_CENTER);
        if (!hasCenter) return ActionResult.fail(s, "Requires a Space Center.");
        if (s.activeSpaceMission != null) return ActionResult.fail(s, "Mission already in progress.");
        if (s.spaceMilestonesCompleted.contains(milestone.name())) {
            return ActionResult.fail(s, milestone.label + " already completed.");
        }
        // Must complete in order
        SpaceMilestone[] order = SpaceMilestone.values();
        for (SpaceMilestone m : order) {
            if (m == milestone) break;
            if (!s.spaceMilestonesCompleted.contains(m.name())) {
                return ActionResult.fail(s, "Must complete " + m.label + " first.");
            }
        }
        if (s.player().treasury < milestone.cost) return ActionResult.fail(s, "Insufficient treasury.");
        s.player().treasury -= milestone.cost;
        s.activeSpaceMission = new SpaceProgress(milestone, s.month + milestone.monthsToComplete);
        addNews(s, "Space mission launched: " + milestone.label + " (ETA " + milestone.monthsToComplete + " months).");
        return ActionResult.ok(s);
    }

    // ===== Trade routes =====

    private static void tickTradeRoutes(GameState s) {
        CountryState p = s.player();
        if (!hasCommerceInfra(p)) return;
        long total = 0;
        for (Treaty t : s.treaties) {
            if (t.type != TreatyType.TRADE) continue;
            CountryState other = s.countries.get(t.withCountryId);
            if (other == null || !hasCommerceInfra(other)) continue;
            long route = 120_000L;  // monthly bonus per active route
            if (s.relations.get(s.playerCountryId, other.country.id) > 50) route += 60_000L;
            total += route;
        }
        if (total > 0) p.treasury += total;
    }

    private static boolean hasCommerceInfra(CountryState cs) {
        for (Building b : cs.buildings) {
            if (b.active && (b.type == BuildingType.PORT || b.type == BuildingType.AIRLINE)) return true;
        }
        return false;
    }

    // ===== Stock market =====

    private static void tickMarket(GameState s, Random rng) {
        CountryState p = s.player();
        // Drift component proportional to player GDP growth direction + random noise.
        int drift = (int) ((p.gdp / 50_000_000L) - 20);  // tuned so a healthy economy nudges up
        int noise = rng.nextInt(81) - 40;                // [-40, +40]
        int newIndex = Math.max(100, s.marketIndex + drift + noise);
        // Treasury earns/loses 0.4% of itself scaled by % change in index.
        if (s.marketIndex > 0) {
            long delta = (p.treasury / 250) * (newIndex - s.marketIndex) / s.marketIndex;
            p.treasury += delta;
        }
        s.marketIndex = newIndex;
    }

    // ===== Nuclear =====

    private static void tickNukeCount(GameState s) {
        int silos = 0;
        for (Building b : s.player().buildings) {
            if (b.active && b.type == BuildingType.NUCLEAR_SILO) silos++;
        }
        s.nukes = silos * 2;
    }

    public static ActionResult nuclearStrike(GameState s, String targetId) {
        if (!s.player().researched.contains("nuclear")) return ActionResult.fail(s, "Nuclear tech not researched.");
        if (s.nukes <= 0) return ActionResult.fail(s, "No warheads in stockpile.");
        if (s.nuclearStrikeUsedThisGame) return ActionResult.fail(s, "Nuclear option already used this game.");
        War found = null;
        for (War w : s.wars) if (w.opponentId.equals(targetId)) { found = w; break; }
        if (found == null) return ActionResult.fail(s, "Must be at war with target to strike.");
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown target.");

        found.playerWarScore = Math.min(100, found.playerWarScore + 50);
        // Devastating but proportional damage to target
        target.gdp = Math.max(0, target.gdp / 2);
        target.military = Math.max(0, target.military - 200);
        target.approval = clamp(target.approval - 30, 0, 100);
        // Global fallout
        s.pollution = clamp(s.pollution + 30, 0, 100);
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, -25);
        }
        s.player().approval = clamp(s.player().approval - 10, 0, 100);
        s.nukes -= 1;
        s.nuclearStrikeUsedThisGame = true;
        addNews(s, "NUCLEAR STRIKE on " + target.country.name + ". Global condemnation.");
        return ActionResult.ok(s);
    }

    // ===== World events =====

    public static ActionResult hostWorldEvent(GameState s, WorldEventType type) {
        CountryState p = s.player();
        if (p.treasury < type.cost) return ActionResult.fail(s, "Need " + (type.cost / 1_000_000) + "M to host.");
        // Cooldown
        for (HostedWorldEvent h : s.hostedWorldEvents) {
            if (s.month - h.monthHosted < WORLD_EVENT_COOLDOWN_MONTHS) {
                return ActionResult.fail(s, "Recently hosted '" + h.type.label + "'. Wait at least "
                        + (WORLD_EVENT_COOLDOWN_MONTHS - (s.month - h.monthHosted)) + " months.");
            }
        }
        p.treasury += type.tourismRevenue - type.cost;
        p.approval = clamp(p.approval + type.approvalBoost, 0, 100);
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, id, type.globalRelationBoost);
        }
        s.hostedWorldEvents.add(new HostedWorldEvent(type, s.month));
        addNews(s, "Hosted " + type.label + " — +" + type.approvalBoost + "% approval, "
                + (type.tourismRevenue / 1_000_000) + "M tourism revenue.");
        return ActionResult.ok(s);
    }

    // ===== State media =====

    public static ActionResult toggleStateMedia(GameState s) {
        s.stateMediaOn = !s.stateMediaOn;
        addNews(s, "State media network " + (s.stateMediaOn ? "ACTIVATED" : "shut down") + ".");
        return ActionResult.ok(s);
    }

    private static int scaleNeg(int v, double mult) {
        // Scale a (possibly negative) approval delta. Positive values pass through unchanged.
        if (v >= 0) return v;
        return (int) Math.round(v * mult);
    }

    // ===== Coup risk =====

    private static void tickCoupRisk(GameState s) {
        if (s.player().approval <= COUP_APPROVAL_THRESHOLD) {
            s.monthsUnderCoupApproval += 1;
            int coupThreshold = COUP_MONTHS_TOLERATED + (s.nationalGuardActive ? 2 : 0);
            if (s.monthsUnderCoupApproval >= coupThreshold) {
                s.gameOver = true;
                s.gameOverReason = "Military coup — approval stayed under " + COUP_APPROVAL_THRESHOLD
                        + "% for " + COUP_MONTHS_TOLERATED + " months.";
            }
        } else {
            s.monthsUnderCoupApproval = 0;
        }
    }

    // ===== Round 17: Census, FIA, Debt Ceiling, Climate Accords, State Funeral, Underground Economy =====

    private static void tickCensus(GameState s, Random rng) {
        if (s.month - s.lastCensusMonth < 12) return;
        s.lastCensusMonth = s.month;
        CountryState p = s.player();
        int buildingCount = p.buildings.size();
        s.censusUrbanPct = Math.min(95, 30 + buildingCount * 2 + s.educationIndex / 5);
        s.censusLiteracyPct = Math.min(99, 40 + s.educationIndex / 2 + s.thinkTankCount * 5);
        int unemp = 25 - (int)(p.gdp / 5_000_000L) - s.educationIndex / 10;
        if (s.austerityActive) unemp += 5;
        s.censusUnemploymentPct = Math.max(2, Math.min(50, unemp));
        if (s.censusUnemploymentPct > 20) {
            p.approval = Math.max(0, p.approval - 3);
            s.news.add(new NewsItem(s.month, "Census: High unemployment (" + s.censusUnemploymentPct + "%) sparks unrest."));
        } else if (s.censusUnemploymentPct < 8) {
            p.approval = Math.min(100, p.approval + 1);
            s.news.add(new NewsItem(s.month, "Census: Low unemployment (" + s.censusUnemploymentPct + "%) — citizens content."));
        } else {
            s.news.add(new NewsItem(s.month, "Census completed — Urban " + s.censusUrbanPct + "%, Literacy " + s.censusLiteracyPct + "%."));
        }
    }

    public static ActionResult triggerEarlyCensus(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        CountryState p = s.player();
        long cost = 2_000_000L;
        if (p.treasury < cost) return new ActionResult(s, "Need $2M");
        if (s.month - s.lastCensusMonth < 3) return new ActionResult(s, "Census too recent");
        p.treasury -= cost;
        s.lastCensusMonth = s.month - 12; // force tick to run next turn
        s.news.add(new NewsItem(s.month, "Early census commissioned for $2M."));
        return new ActionResult(s, null);
    }

    private static void tickFIA(GameState s, Random rng) {
        if (s.fiaLevel <= 0) return;
        if (s.month % 3 != 0) return; // reports every 3 months
        int reportsGenerated = 0;
        for (String embassyId : s.embassies) {
            if (rng.nextInt(100) < 20 + s.fiaLevel * 20) {
                CountryState target = s.countries.get(embassyId);
                if (target == null) continue;
                String detail = "FIA intel on " + target.country.name + ": Treasury ~$"
                        + (target.treasury / 1_000_000) + "M, Military " + target.military
                        + ", Approval " + target.approval + "%";
                s.intelReports.add(new IntelReport(embassyId, s.month, detail));
                reportsGenerated++;
            }
        }
        if (reportsGenerated > 0) {
            s.news.add(new NewsItem(s.month, "FIA produced " + reportsGenerated + " intel report(s)."));
        }
    }

    public static ActionResult upgradeFIA(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        if (s.fiaLevel >= 3) return new ActionResult(s, "FIA already max level");
        long cost = (s.fiaLevel + 1) * 5_000_000L;
        CountryState p = s.player();
        if (p.treasury < cost) return new ActionResult(s, "Need $" + (cost / 1_000_000) + "M");
        p.treasury -= cost;
        s.fiaLevel++;
        s.news.add(new NewsItem(s.month, "FIA upgraded to Level " + s.fiaLevel + "."));
        return new ActionResult(s, null);
    }

    private static void tickDebtCeiling(GameState s) {
        CountryState p = s.player();
        if (s.nationalDebt > s.debtCeiling) {
            // Over ceiling: credit rating tanks
            if (s.creditRating.ordinal() < CreditRating.values().length - 1) {
                s.creditRating = CreditRating.values()[Math.min(CreditRating.values().length - 1, s.creditRating.ordinal() + 1)];
            }
            p.approval = Math.max(0, p.approval - 1);
        }
        if (s.austerityActive) {
            p.gdp = (long)(p.gdp * 0.98);
            s.nationalDebt = Math.max(0, s.nationalDebt - 500_000L);
            p.approval = Math.max(0, p.approval - 1);
        }
    }

    public static ActionResult raiseDebtCeiling(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        CountryState p = s.player();
        s.debtCeiling += 50_000_000L;
        p.approval = Math.max(0, p.approval - 5);
        s.news.add(new NewsItem(s.month, "Debt ceiling raised to $" + (s.debtCeiling / 1_000_000) + "M. Public disapproves."));
        return new ActionResult(s, null);
    }

    public static ActionResult toggleAusterity(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        s.austerityActive = !s.austerityActive;
        s.news.add(new NewsItem(s.month, s.austerityActive ? "Austerity measures enacted." : "Austerity measures lifted."));
        return new ActionResult(s, null);
    }

    private static void tickClimateAccords(GameState s) {
        if (!s.climateAccordSigned) return;
        // Pollution reduction bonus for signatories
        s.pollution = Math.max(0, s.pollution - 1);
        // Check if player built coal while in accord — penalty
        CountryState p = s.player();
        long coalCount = 0;
        for (Building b : p.buildings) {
            if (b.type == BuildingType.COAL_PLANT) coalCount++;
        }
        if (coalCount > 2) {
            s.news.add(new NewsItem(s.month, "Climate accord partners criticize excessive coal usage."));
            for (String memberId : s.climateAccordMembers) {
                if (!memberId.equals(s.playerCountryId)) {
                    s.relations.adjust(s.playerCountryId, memberId, -2);
                }
            }
        }
    }

    public static ActionResult joinClimateAccord(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        if (s.climateAccordSigned) return new ActionResult(s, "Already signed");
        s.climateAccordSigned = true;
        if (!s.climateAccordMembers.contains(s.playerCountryId)) {
            s.climateAccordMembers.add(s.playerCountryId);
        }
        // AI countries with approval > 50 or democracy join
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            if (cs.approval > 50 && !s.climateAccordMembers.contains(cs.country.id)) {
                s.climateAccordMembers.add(cs.country.id);
            }
        }
        for (String memberId : s.climateAccordMembers) {
            if (!memberId.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, memberId, 5);
            }
        }
        s.news.add(new NewsItem(s.month, "Signed Climate Accord with " + (s.climateAccordMembers.size() - 1) + " nations."));
        return new ActionResult(s, null);
    }

    public static ActionResult leaveClimateAccord(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        if (!s.climateAccordSigned) return new ActionResult(s, "Not in accord");
        s.climateAccordSigned = false;
        for (String memberId : s.climateAccordMembers) {
            if (!memberId.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, memberId, -10);
            }
        }
        s.climateAccordMembers.remove(s.playerCountryId);
        s.news.add(new NewsItem(s.month, "Left Climate Accord — relations damaged with all signatories."));
        return new ActionResult(s, null);
    }

    private static void maybeStateFuneral(GameState s, Random rng) {
        if (s.pendingFuneralLeaderId != null) return; // one at a time
        if (s.month < 24) return;
        if (rng.nextInt(100) >= 4) return; // ~4% per month
        List<String> candidates = new ArrayList<>();
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            if (s.relations.get(s.playerCountryId, cs.country.id) > -20) {
                candidates.add(cs.country.id);
            }
        }
        if (candidates.isEmpty()) return;
        String deceased = candidates.get(rng.nextInt(candidates.size()));
        s.pendingFuneralLeaderId = deceased;
        CountryState dc = s.countries.get(deceased);
        s.news.add(new NewsItem(s.month, "The leader of " + dc.country.name + " has passed away. Host a state funeral?"));
    }

    public static ActionResult hostStateFuneral(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        if (s.pendingFuneralLeaderId == null) return new ActionResult(s, "No pending funeral");
        CountryState p = s.player();
        long cost = 3_000_000L;
        if (p.treasury < cost) return new ActionResult(s, "Need $3M");
        p.treasury -= cost;
        s.funeralMonth = s.month;
        String deceased = s.pendingFuneralLeaderId;
        s.pendingFuneralLeaderId = null;
        // Boost relations with all countries that have positive relations
        int attended = 0;
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            int rel = s.relations.get(s.playerCountryId, cs.country.id);
            if (rel > -10) {
                s.relations.adjust(s.playerCountryId, cs.country.id, 8);
                attended++;
            }
        }
        p.approval = Math.min(100, p.approval + 3);
        CountryState dc = s.countries.get(deceased);
        s.news.add(new NewsItem(s.month, "State funeral for " + dc.country.name + "'s leader — " + attended + " nations attended. Relations boosted."));
        return new ActionResult(s, null);
    }

    public static ActionResult skipStateFuneral(GameState s) {
        if (s.pendingFuneralLeaderId == null) return new ActionResult(s, "No pending funeral");
        s.pendingFuneralLeaderId = null;
        s.news.add(new NewsItem(s.month, "Declined to host state funeral."));
        return new ActionResult(s, null);
    }

    private static void tickUndergroundEconomy(GameState s) {
        int growthFactor = s.corruption / 10 + s.tariffLevel.ordinal() * 3;
        if (s.undergroundCrackdownActive) growthFactor -= 8;
        CountryState p = s.player();
        if (growthFactor > 0) {
            s.undergroundGdp += growthFactor * 100_000L;
        } else {
            s.undergroundGdp = Math.max(0, s.undergroundGdp - 500_000L);
        }
        // Shadow economy generates some untaxed revenue for treasury
        long shadowRevenue = s.undergroundGdp / 50;
        p.treasury += shadowRevenue;
        // High underground economy increases rebellion chance
        if (s.undergroundGdp > 20_000_000L && s.activeRebellion == null) {
            if (new Random(s.month * 31L).nextInt(100) < 5) {
                s.activeRebellion = new Rebellion(30);
                s.news.add(new NewsItem(s.month, "Criminal syndicates from underground economy spark rebellion!"));
            }
        }
        if (s.undergroundCrackdownActive) {
            p.treasury -= 1_000_000L;
            p.approval = Math.max(0, p.approval - 1);
            s.corruption = Math.max(0, s.corruption - 2);
        }
    }

    public static ActionResult toggleUndergroundCrackdown(GameState s) {
        if (s.gameOver) return new ActionResult(s, "Game over");
        s.undergroundCrackdownActive = !s.undergroundCrackdownActive;
        s.news.add(new NewsItem(s.month, s.undergroundCrackdownActive
                ? "Crackdown on underground economy launched." : "Underground economy crackdown ended."));
        return new ActionResult(s, null);
    }

    // ===== Round 18: Lottery, Back-Channel, Tourism Campaign, Water Crisis, National Guard, Media Censorship =====

    // --- National Lottery ---

    private static void tickLottery(GameState s) {
        if (!s.lotteryActive) { s.lotteryMonthlyIncome = 0; return; }
        long base = 500_000L + s.playerPopulation / 200;
        s.lotteryMonthlyIncome = base;
        s.player().treasury += base;
        s.corruption = clamp(s.corruption + 1, 0, 100);
    }

    public static ActionResult toggleLottery(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        if (!s.lotteryActive) {
            long cost = 2_000_000L;
            if (p.treasury < cost) return ActionResult.fail(s, "Need $2M to set up lottery");
            p.treasury -= cost;
            s.lotteryActive = true;
            addNews(s, "National Lottery launched! Expected ~$" + ((500_000L + s.playerPopulation / 200) / 1_000_000) + "M/mo income.");
        } else {
            s.lotteryActive = false;
            p.approval = Math.min(100, p.approval + 2);
            addNews(s, "National Lottery shut down. +2 approval from anti-gambling groups.");
        }
        return ActionResult.ok(s);
    }

    // --- Back-Channel Diplomacy ---

    public static ActionResult backChannelPeace(GameState s, String enemyId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        long cost = 3_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $3M");
        War activeWar = null;
        for (War w : s.wars) {
            if (w.opponentId.equals(enemyId)) {
                activeWar = w;
                break;
            }
        }
        if (activeWar == null) return ActionResult.fail(s, "Not at war with this nation");
        Integer lastAttempt = s.backChannelCooldowns.get(enemyId);
        if (lastAttempt != null && s.month - lastAttempt < 6)
            return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - lastAttempt)) + " months");
        p.treasury -= cost;
        s.backChannelCooldowns.put(enemyId, s.month);
        Random rng = new Random(s.month * 17L + enemyId.hashCode());
        int chance = 30 + s.culturalInfluence / 5 + (s.fiaLevel * 5);
        if (rng.nextInt(100) < chance) {
            s.wars.remove(activeWar);
            long reparation = 2_000_000L;
            p.treasury += reparation;
            s.relations.adjust(s.playerCountryId, enemyId, 10);
            s.warsWonByPlayer++;
            addNews(s, "Back-channel with " + s.countries.get(enemyId).country.name
                    + " succeeded! Peace + $" + (reparation / 1_000_000) + "M reparations.");
        } else {
            addNews(s, "Back-channel with " + s.countries.get(enemyId).country.name + " failed. $3M wasted.");
        }
        return ActionResult.ok(s);
    }

    // --- Tourism Campaign ---

    private static void tickTourismCampaign(GameState s) {
        if (!s.tourismCampaignActive) return;
        if (s.month >= s.tourismCampaignEndMonth) {
            s.tourismCampaignActive = false;
            addNews(s, "Tourism campaign ended.");
        }
    }

    public static ActionResult launchTourismCampaign(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.tourismCampaignActive) return ActionResult.fail(s, "Campaign already running");
        CountryState p = s.player();
        long cost = 4_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $4M");
        p.treasury -= cost;
        s.tourismCampaignActive = true;
        s.tourismCampaignEndMonth = s.month + 12;
        addNews(s, "Tourism campaign launched! +50% tourism revenue for 12 months.");
        return ActionResult.ok(s);
    }

    // --- Water Crisis ---

    private static void tickWaterCrisis(GameState s, Random rng) {
        int pressureUp = 0;
        if (s.currentWeather == Weather.DROUGHT || s.currentWeather == Weather.HEATWAVE) pressureUp += 5;
        if (s.playerPopulation > 50_000_000) pressureUp += 2;
        int mitigation = s.desalinationPlants * 8;
        s.waterScarcity = clamp(s.waterScarcity + pressureUp - mitigation - 1, 0, 100);
        if (s.waterScarcity > 60) {
            s.foodSecurity = Math.max(0, s.foodSecurity - 3);
            s.player().approval = Math.max(0, s.player().approval - 2);
            if (s.waterScarcity > 80 && s.month % 3 == 0) {
                addNews(s, "WATER CRISIS — scarcity at " + s.waterScarcity + "%. Food and approval falling.");
            }
        }
    }

    public static ActionResult buildDesalinationPlant(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        long cost = 8_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $8M");
        if (s.desalinationPlants >= 5) return ActionResult.fail(s, "Max 5 plants");
        p.treasury -= cost;
        s.desalinationPlants++;
        addNews(s, "Desalination plant #" + s.desalinationPlants + " built. Water scarcity mitigation improved.");
        return ActionResult.ok(s);
    }

    // --- National Guard ---

    private static void tickNationalGuard(GameState s) {
        if (!s.nationalGuardActive) return;
        s.player().treasury -= 500_000L;
    }

    public static ActionResult toggleNationalGuard(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        if (!s.nationalGuardActive) {
            long cost = 3_000_000L;
            if (p.treasury < cost) return ActionResult.fail(s, "Need $3M to establish National Guard");
            p.treasury -= cost;
            s.nationalGuardActive = true;
            addNews(s, "National Guard established. Rebellion suppression doubled, +2 coup tolerance.");
        } else {
            s.nationalGuardActive = false;
            addNews(s, "National Guard disbanded.");
        }
        return ActionResult.ok(s);
    }

    // --- Media Censorship ---

    private static void tickMediaCensorship(GameState s) {
        if (!s.mediaCensorshipActive) return;
        s.civilLiberties = Math.max(0, s.civilLiberties - 3);
        // Relations penalty with democracies every 6 months
        if (s.month % 6 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (cs.country.id.equals(s.playerCountryId)) continue;
                if (cs.approval > 60) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, -2);
                }
            }
            addNews(s, "International criticism of media censorship.");
        }
    }

    public static ActionResult toggleMediaCensorship(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.mediaCensorshipActive = !s.mediaCensorshipActive;
        if (s.mediaCensorshipActive) {
            addNews(s, "Media censorship enacted. Scandal damage halved, but civil liberties erode.");
        } else {
            s.player().approval = Math.min(100, s.player().approval + 3);
            addNews(s, "Media censorship lifted. +3 approval.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 19: National Airline, Arms Limitation, Population Policy, Cyber Defense, Heritage Sites, Asylum =====

    // --- National Airline ---

    private static void tickNationalAirline(GameState s) {
        if (!s.nationalAirlineActive) { s.airlineRevenue = 0; return; }
        int friendlyCount = 0;
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId) && s.relations.get(s.playerCountryId, id) > 10) friendlyCount++;
        }
        s.airlineRevenue = (long) s.airlineRoutes * 80_000L + friendlyCount * 60_000L;
        s.player().treasury += s.airlineRevenue;
    }

    public static ActionResult establishNationalAirline(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.nationalAirlineActive) return ActionResult.fail(s, "Airline already exists");
        CountryState p = s.player();
        long cost = 10_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $10M");
        p.treasury -= cost;
        s.nationalAirlineActive = true;
        addNews(s, "National airline established. Revenue scales with routes and relations.");
        return ActionResult.ok(s);
    }

    public static ActionResult privatizeAirline(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.nationalAirlineActive) return ActionResult.fail(s, "No airline to privatize");
        s.nationalAirlineActive = false;
        s.player().treasury += 15_000_000L;
        addNews(s, "National airline privatized for $15M. No more recurring revenue.");
        return ActionResult.ok(s);
    }

    // --- Arms Limitation Treaty ---

    private static void tickArmsLimitation(GameState s) {
        if (!s.armsLimitationSigned) return;
        s.player().treasury += 1_000_000L;
        if (s.player().military > s.armsLimitationMilitaryCap) {
            s.player().military = s.armsLimitationMilitaryCap;
        }
    }

    public static ActionResult signArmsLimitation(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.armsLimitationSigned) return ActionResult.fail(s, "Already signed");
        s.armsLimitationSigned = true;
        s.armsLimitationMilitaryCap = s.player().military;
        s.armsLimitationMembers.clear();
        s.armsLimitationMembers.add(s.playerCountryId);
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            int rel = s.relations.get(s.playerCountryId, cs.country.id);
            if (rel > 20) {
                s.armsLimitationMembers.add(cs.country.id);
                s.relations.adjust(s.playerCountryId, cs.country.id, 5);
            }
        }
        addNews(s, "Arms Limitation Treaty signed with " + (s.armsLimitationMembers.size() - 1)
                + " nations. Military capped at " + s.armsLimitationMilitaryCap + ". Saving $1M/mo.");
        return ActionResult.ok(s);
    }

    public static ActionResult breakArmsLimitation(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.armsLimitationSigned) return ActionResult.fail(s, "Not in treaty");
        s.armsLimitationSigned = false;
        for (String memberId : s.armsLimitationMembers) {
            if (!memberId.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, memberId, -15);
            }
        }
        addNews(s, "Broke Arms Limitation Treaty! Relations tanked with all " + (s.armsLimitationMembers.size() - 1) + " signatories.");
        s.armsLimitationMembers.clear();
        return ActionResult.ok(s);
    }

    // --- Population Policy ---

    private static void tickPopulationPolicy(GameState s) {
        switch (s.populationPolicy) {
            case PRO_NATALIST:
                s.player().treasury -= 1_000_000L;
                s.playerPopulation += s.playerPopulation / 500;
                s.factions.workers += 1;
                s.foodSecurity = Math.max(0, s.foodSecurity - 1);
                break;
            case ONE_CHILD:
                s.playerPopulation = Math.max(1_000_000, s.playerPopulation - s.playerPopulation / 800);
                s.foodSecurity = Math.min(100, s.foodSecurity + 1);
                s.waterScarcity = Math.max(0, s.waterScarcity - 1);
                break;
            case NEUTRAL:
            default:
                s.playerPopulation += s.playerPopulation / 1200;
                break;
        }
    }

    public static ActionResult setPopulationPolicy(GameState s, PopulationPolicy policy) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.populationPolicy == policy) return ActionResult.fail(s, "Already active");
        PopulationPolicy old = s.populationPolicy;
        s.populationPolicy = policy;
        if (policy == PopulationPolicy.ONE_CHILD) {
            s.player().approval = Math.max(0, s.player().approval - 5);
        }
        addNews(s, "Population policy changed: " + old.label + " → " + policy.label + ".");
        return ActionResult.ok(s);
    }

    // --- Cyber Defense Grid ---

    public static ActionResult upgradeCyberDefense(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.cyberDefenseLevel >= 3) return ActionResult.fail(s, "Max level");
        long cost = (s.cyberDefenseLevel + 1) * 5_000_000L;
        CountryState p = s.player();
        if (p.treasury < cost) return ActionResult.fail(s, "Need $" + (cost / 1_000_000) + "M");
        p.treasury -= cost;
        s.cyberDefenseLevel++;
        addNews(s, "Cyber Defense Grid upgraded to Level " + s.cyberDefenseLevel + ".");
        return ActionResult.ok(s);
    }

    // --- Heritage Sites ---

    private static void tickHeritageSites(GameState s) {
        if (s.heritageSiteCount <= 0) return;
        s.culturalInfluence = clamp(s.culturalInfluence + s.heritageSiteCount, 0, 100);
    }

    public static ActionResult designateHeritageSite(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.heritageSiteCount >= 3) return ActionResult.fail(s, "Max 3 heritage sites");
        CountryState p = s.player();
        long cost = 3_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $3M");
        p.treasury -= cost;
        s.heritageSiteCount++;
        s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100);
        addNews(s, "Heritage Site #" + s.heritageSiteCount + " designated. +5 cultural influence, tourism boosted.");
        return ActionResult.ok(s);
    }

    // --- Political Asylum ---

    private static void tickAsylumIntel(GameState s, Random rng) {
        if (s.asylumGrants.isEmpty()) return;
        if (s.month % 4 != 0) return;
        for (String sourceId : s.asylumGrants.keySet()) {
            if (rng.nextInt(100) < 40) {
                CountryState target = s.countries.get(sourceId);
                if (target == null) continue;
                String detail = "Asylum intel on " + target.country.name + ": Military " + target.military
                        + ", Treasury ~$" + (target.treasury / 1_000_000) + "M";
                s.intelReports.add(new IntelReport(sourceId, s.month, detail));
            }
        }
    }

    public static ActionResult grantAsylum(GameState s, String sourceCountryId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.asylumGrants.containsKey(sourceCountryId)) return ActionResult.fail(s, "Already granted from this nation");
        if (s.asylumGrants.size() >= 5) return ActionResult.fail(s, "Max 5 asylum grants");
        s.asylumGrants.put(sourceCountryId, s.month);
        s.relations.adjust(s.playerCountryId, sourceCountryId, -15);
        // Boost relations with democracies
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId) || cs.country.id.equals(sourceCountryId)) continue;
            if (cs.approval > 50) {
                s.relations.adjust(s.playerCountryId, cs.country.id, 3);
            }
        }
        CountryState src = s.countries.get(sourceCountryId);
        addNews(s, "Granted political asylum to dissidents from " + (src != null ? src.country.name : sourceCountryId)
                + ". Relations with source tanked, democracies approve.");
        return ActionResult.ok(s);
    }

    // ===== Round 20: Transit, State Religion, Foreign Students, Border Wall, Sports League, Pandemic Prep =====

    // --- Public Transit ---

    private static void tickTransit(GameState s) {
        if (s.transitLevel <= 0) return;
        s.pollution = Math.max(0, s.pollution - s.transitLevel * 3);
        s.player().gdp += s.transitLevel * 200_000L;
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
    }

    public static ActionResult upgradeTransit(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.transitLevel >= 3) return ActionResult.fail(s, "Max level");
        long cost = 5_000_000L;
        CountryState p = s.player();
        if (p.treasury < cost) return ActionResult.fail(s, "Need $5M");
        p.treasury -= cost;
        s.transitLevel++;
        addNews(s, "Public transit upgraded to Level " + s.transitLevel + ". Pollution -" + (s.transitLevel * 3) + "/mo, GDP +" + (s.transitLevel * 200) + "K/mo.");
        return ActionResult.ok(s);
    }

    // --- State Religion ---

    private static void tickStateReligion(GameState s) {
        switch (s.stateReligion) {
            case OFFICIAL:
                s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
                break;
            case SECULAR:
                s.civilLiberties = clamp(s.civilLiberties + 1, 0, 100);
                break;
            default:
                break;
        }
        if (s.month % 12 == 0 && s.stateReligion != StateReligion.NONE) {
            for (CountryState cs : s.countries.values()) {
                if (cs.country.id.equals(s.playerCountryId)) continue;
                if (s.stateReligion == StateReligion.OFFICIAL && cs.approval > 60) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, -2);
                } else if (s.stateReligion == StateReligion.OFFICIAL && cs.approval <= 40) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, 2);
                } else if (s.stateReligion == StateReligion.SECULAR && cs.approval > 60) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, 2);
                }
            }
        }
    }

    public static ActionResult setStateReligion(GameState s, StateReligion religion) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.stateReligion == religion) return ActionResult.fail(s, "Already set");
        s.stateReligion = religion;
        if (religion == StateReligion.OFFICIAL) {
            s.factions.workers += 5;
            s.player().approval = clamp(s.player().approval - 3, 0, 100);
        } else if (religion == StateReligion.SECULAR) {
            s.factions.intellectuals += 5;
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
        }
        addNews(s, "State religion policy: " + religion.label + ".");
        return ActionResult.ok(s);
    }

    // --- Foreign Students Program ---

    private static void tickForeignStudents(GameState s) {
        if (!s.foreignStudentsActive) { s.studentTuitionIncome = 0; return; }
        s.player().treasury -= 1_000_000L;
        long tuition = (s.educationIndex / 10) * 300_000L;
        s.studentTuitionIncome = tuition;
        s.player().treasury += tuition;
        s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
        if (s.month % 12 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, 2);
                }
            }
        }
    }

    public static ActionResult toggleForeignStudents(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.foreignStudentsActive && s.educationIndex < 50) {
            return ActionResult.fail(s, "Need education index >= 50");
        }
        s.foreignStudentsActive = !s.foreignStudentsActive;
        addNews(s, s.foreignStudentsActive
                ? "Foreign Students Program launched. Tuition income + relation boosts."
                : "Foreign Students Program ended.");
        return ActionResult.ok(s);
    }

    // --- Border Wall ---

    private static void tickBorderWall(GameState s) {
        if (!s.borderWallBuilt) return;
        s.player().treasury -= 500_000L;
    }

    public static ActionResult buildBorderWall(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.borderWallBuilt) return ActionResult.fail(s, "Wall already built");
        CountryState p = s.player();
        long cost = 6_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $6M");
        p.treasury -= cost;
        s.borderWallBuilt = true;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, cs.country.id, -5);
            }
        }
        addNews(s, "Border wall constructed. Refugee upkeep halved, rebellion weakened. Relations damaged.");
        return ActionResult.ok(s);
    }

    public static ActionResult demolishBorderWall(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.borderWallBuilt) return ActionResult.fail(s, "No wall");
        s.borderWallBuilt = false;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, cs.country.id, 3);
            }
        }
        s.player().approval = clamp(s.player().approval + 2, 0, 100);
        addNews(s, "Border wall demolished. Relations improved, +2 approval.");
        return ActionResult.ok(s);
    }

    // --- National Sports League ---

    private static void tickSportsLeague(GameState s) {
        if (!s.sportsLeagueActive) return;
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
        // Annual championship
        if (s.month % 12 == 6 && s.month != s.lastChampionshipMonth) {
            s.lastChampionshipMonth = s.month;
            s.player().treasury += 2_000_000L;
            s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
            addNews(s, "National Championship! +$2M revenue, +3 cultural influence.");
        }
    }

    public static ActionResult toggleSportsLeague(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        if (!s.sportsLeagueActive) {
            long cost = 4_000_000L;
            if (p.treasury < cost) return ActionResult.fail(s, "Need $4M");
            p.treasury -= cost;
            s.sportsLeagueActive = true;
            addNews(s, "National Sports League established! +approval, annual championships.");
        } else {
            s.sportsLeagueActive = false;
            p.approval = Math.max(0, p.approval - 3);
            addNews(s, "National Sports League disbanded. -3 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult hostInternationalChampionship(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.sportsLeagueActive) return ActionResult.fail(s, "Need sports league first");
        if (s.month - s.lastChampionshipMonth < 12) return ActionResult.fail(s, "Cooldown: wait for next year");
        CountryState p = s.player();
        long cost = 5_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $5M");
        p.treasury -= cost;
        s.lastChampionshipMonth = s.month;
        s.culturalInfluence = clamp(s.culturalInfluence + 8, 0, 100);
        s.monthlyTourismRevenue += 500_000;
        p.approval = clamp(p.approval + 5, 0, 100);
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, cs.country.id, 3);
            }
        }
        addNews(s, "International Championship hosted! +8 cultural influence, +5 approval, tourism boosted.");
        return ActionResult.ok(s);
    }

    // --- Pandemic Preparedness ---

    public static ActionResult upgradePandemicPrep(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.pandemicPrepLevel >= 3) return ActionResult.fail(s, "Max level");
        long cost = 3_000_000L;
        CountryState p = s.player();
        if (p.treasury < cost) return ActionResult.fail(s, "Need $3M");
        p.treasury -= cost;
        s.pandemicPrepLevel++;
        s.healthcareRating = clamp(s.healthcareRating + 5, 0, 100);
        addNews(s, "Pandemic Preparedness upgraded to Level " + s.pandemicPrepLevel
                + ". Pandemic damage reduced by " + (s.pandemicPrepLevel * 33) + "%. Healthcare +5.");
        return ActionResult.ok(s);
    }

    // ===== Round 21: Archives, Intel Alliance, Currency Peg, Disaster Relief, Envoys, National Brand =====

    // --- National Archives ---

    private static void tickArchives(GameState s) {
        if (!s.archivesBuilt) return;
        s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
    }

    public static ActionResult buildArchives(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.archivesBuilt) return ActionResult.fail(s, "Archives already built");
        CountryState p = s.player();
        long cost = 5_000_000L;
        if (p.treasury < cost) return ActionResult.fail(s, "Need $5M");
        p.treasury -= cost;
        s.archivesBuilt = true;
        addNews(s, "National Archives established. +10 legacy score, +2 cultural influence/mo.");
        return ActionResult.ok(s);
    }

    // --- Intelligence Sharing Alliance ---

    private static void tickIntelAlliance(GameState s, Random rng) {
        if (!s.intelAllianceActive) return;
        s.player().treasury -= 1_000_000L;
        if (s.month % 3 != 0) return;
        for (String memberId : s.intelAllianceMembers) {
            CountryState member = s.countries.get(memberId);
            if (member == null) continue;
            for (String otherId : s.countries.keySet()) {
                if (otherId.equals(s.playerCountryId) || otherId.equals(memberId)) continue;
                if (rng.nextInt(100) < 15) {
                    CountryState target = s.countries.get(otherId);
                    if (target == null) continue;
                    s.intelReports.add(new IntelReport(otherId, s.month,
                            "Shared intel via " + member.country.name + ": " + target.country.name
                                    + " mil=" + target.military + " treas=$" + (target.treasury / 1_000_000) + "M"));
                    break;
                }
            }
        }
    }

    public static ActionResult formIntelAlliance(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.intelAllianceActive) return ActionResult.fail(s, "Already active");
        if (s.embassies.size() < 3) return ActionResult.fail(s, "Need 3+ embassies");
        s.intelAllianceActive = true;
        s.intelAllianceMembers.clear();
        for (String embId : s.embassies) {
            if (s.relations.get(s.playerCountryId, embId) > 10) {
                s.intelAllianceMembers.add(embId);
            }
        }
        addNews(s, "Intelligence Sharing Alliance formed with " + s.intelAllianceMembers.size() + " nations. $1M/mo upkeep.");
        return ActionResult.ok(s);
    }

    public static ActionResult disbandIntelAlliance(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.intelAllianceActive) return ActionResult.fail(s, "No alliance");
        s.intelAllianceActive = false;
        s.intelAllianceMembers.clear();
        addNews(s, "Intelligence Sharing Alliance disbanded.");
        return ActionResult.ok(s);
    }

    // --- Currency Peg ---

    private static void tickCurrencyPeg(GameState s) {
        if (s.currencyPegTargetId == null) return;
        CountryState target = s.countries.get(s.currencyPegTargetId);
        if (target == null) { s.currencyPegTargetId = null; return; }
        s.inflation = clamp(s.inflation - 2, 0, 100);
    }

    public static ActionResult pegCurrency(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.currencyPegTargetId != null) return ActionResult.fail(s, "Already pegged");
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown nation");
        if (s.relations.get(s.playerCountryId, targetId) < 20)
            return ActionResult.fail(s, "Need relations > 20");
        s.currencyPegTargetId = targetId;
        addNews(s, "Currency pegged to " + target.country.name + ". Inflation stabilizes. Cannot print money.");
        return ActionResult.ok(s);
    }

    public static ActionResult breakCurrencyPeg(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.currencyPegTargetId == null) return ActionResult.fail(s, "No peg to break");
        String targetName = s.currencyPegTargetId;
        CountryState t = s.countries.get(s.currencyPegTargetId);
        if (t != null) targetName = t.country.name;
        s.currencyPegTargetId = null;
        s.inflation = clamp(s.inflation + 15, 0, 100);
        addNews(s, "Currency peg with " + targetName + " broken! Inflation spike +15.");
        return ActionResult.ok(s);
    }

    // --- Disaster Relief Agency ---

    public static ActionResult upgradeDisasterRelief(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.disasterReliefLevel >= 3) return ActionResult.fail(s, "Max level");
        long cost = 3_000_000L;
        CountryState p = s.player();
        if (p.treasury < cost) return ActionResult.fail(s, "Need $3M");
        p.treasury -= cost;
        s.disasterReliefLevel++;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "Disaster Relief Agency upgraded to Level " + s.disasterReliefLevel
                + ". Disaster damage -" + (s.disasterReliefLevel * 33) + "%. +3 approval.");
        return ActionResult.ok(s);
    }

    // --- Diplomatic Envoys ---

    private static void tickEnvoys(GameState s) {
        for (String targetId : s.envoys.keySet()) {
            s.player().treasury -= 500_000L;
            s.relations.adjust(s.playerCountryId, targetId, 2);
        }
    }

    public static ActionResult sendEnvoy(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.envoys.size() >= 3) return ActionResult.fail(s, "Max 3 envoys");
        if (s.envoys.containsKey(targetId)) return ActionResult.fail(s, "Envoy already posted");
        s.envoys.put(targetId, s.month);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Envoy sent to " + (t != null ? t.country.name : targetId) + ". +2 relations/mo, $500K/mo upkeep.");
        return ActionResult.ok(s);
    }

    public static ActionResult recallEnvoy(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.envoys.containsKey(targetId)) return ActionResult.fail(s, "No envoy there");
        s.envoys.remove(targetId);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Envoy recalled from " + (t != null ? t.country.name : targetId) + ".");
        return ActionResult.ok(s);
    }

    // --- National Brand ---

    private static void tickNationalBrand(GameState s) {
        if (s.nationalBrand == null) return;
        CountryState p = s.player();
        switch (s.nationalBrand) {
            case TECH_HUB:
                p.gdp += 500_000L;
                s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
                break;
            case AGRI_POWER:
                s.foodSecurity = clamp(s.foodSecurity + 2, 0, 100);
                s.pollution = Math.max(0, s.pollution - 2);
                p.gdp += 300_000L;
                break;
            case MILITARY_FORTRESS:
                if (s.month % 12 == 0) p.military += 20;
                break;
            case CULTURAL_CAPITAL:
                s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
                p.gdp += 200_000L;
                break;
        }
    }

    public static ActionResult chooseNationalBrand(GameState s, NationalBrand brand) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.nationalBrand != null) return ActionResult.fail(s, "Brand already chosen (permanent)");
        s.nationalBrand = brand;
        addNews(s, "National brand declared: " + brand.label + ". Permanent passive bonuses active.");
        return ActionResult.ok(s);
    }

    // ===== Round 22: Whistleblower, Foreign Base, Pension, Space Tourism, Digital Currency, Free Trade Zone =====

    // --- Whistleblower System ---

    private static void tickWhistleblower(GameState s, Random rng) {
        if (!s.whistleblowerActive) return;
        s.corruption = Math.max(0, s.corruption - 3);
        if (rng.nextInt(100) < 20) {
            GameEvent ev = new GameEvent();
            ev.id = "whistle-" + s.month;
            ev.kind = EventKind.SCANDAL;
            ev.month = s.month;
            ev.title = "Whistleblower Exposé";
            ev.body = "A whistleblower has leaked damaging information about government officials.";
            ev.choices.add(new EventChoice("Praise transparency").approval(3).treasury(-500_000));
            ev.choices.add(new EventChoice("Damage control").approval(-3).treasury(-1_000_000));
            ev.choices.add(new EventChoice("Discredit the leaker").approval(-5));
            s.pendingEvents.add(ev);
        }
    }

    public static ActionResult toggleWhistleblower(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.whistleblowerActive = !s.whistleblowerActive;
        addNews(s, s.whistleblowerActive
                ? "Whistleblower protections enacted. Corruption drops faster, but scandals may emerge."
                : "Whistleblower protections removed.");
        return ActionResult.ok(s);
    }

    // --- Foreign Military Base ---

    private static void tickForeignBase(GameState s) {
        if (!s.foreignBaseActive) return;
        s.player().treasury += 2_000_000L;
        s.civilLiberties = Math.max(0, s.civilLiberties - 1);
    }

    public static ActionResult inviteForeignBase(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.foreignBaseActive) return ActionResult.fail(s, "Base already active");
        String bestAlly = null; int bestRel = 0;
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            int rel = s.relations.get(s.playerCountryId, cs.country.id);
            if (rel > bestRel && cs.military > 300) { bestRel = rel; bestAlly = cs.country.id; }
        }
        if (bestAlly == null || bestRel < 30) return ActionResult.fail(s, "Need a strong ally with relations > 30");
        s.foreignBaseActive = true;
        s.foreignBaseAllyId = bestAlly;
        s.player().military += 100;
        s.factions.workers -= 3;
        s.factions.intellectuals -= 3;
        CountryState ally = s.countries.get(bestAlly);
        addNews(s, ally.country.name + " military base established. +100 military, +$2M/mo rent. Civil liberties erode.");
        return ActionResult.ok(s);
    }

    public static ActionResult evictForeignBase(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.foreignBaseActive) return ActionResult.fail(s, "No base to evict");
        s.foreignBaseActive = false;
        s.player().military -= 100;
        if (s.foreignBaseAllyId != null) {
            s.relations.adjust(s.playerCountryId, s.foreignBaseAllyId, -20);
        }
        s.foreignBaseAllyId = null;
        addNews(s, "Foreign military base evicted. -100 military, relations damaged.");
        return ActionResult.ok(s);
    }

    // --- National Pension Fund ---

    private static void tickPensionFund(GameState s) {
        if (!s.pensionFundActive) return;
        s.player().treasury -= 2_000_000L;
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
        s.factions.workers += 1;
    }

    public static ActionResult togglePensionFund(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.pensionFundActive) {
            s.pensionFundActive = true;
            addNews(s, "National Pension Fund established. $2M/mo, +approval, workers happy.");
        } else {
            s.pensionFundActive = false;
            s.player().approval = Math.max(0, s.player().approval - 8);
            s.factions.workers -= 10;
            addNews(s, "Pension Fund defunded! -8 approval, workers furious.");
        }
        return ActionResult.ok(s);
    }

    // --- Space Tourism ---

    private static void tickSpaceTourism(GameState s) {
        if (!s.spaceTourismActive) { s.spaceTourismRevenue = 0; return; }
        int milestones = s.spaceMilestonesCompleted.size();
        long revenue = milestones * 500_000L;
        s.spaceTourismRevenue = revenue;
        s.player().treasury += revenue;
        s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
    }

    public static ActionResult toggleSpaceTourism(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.spaceTourismActive) {
            if (s.spaceMilestonesCompleted.size() < 2)
                return ActionResult.fail(s, "Need 2+ space milestones");
            s.spaceTourismActive = true;
            addNews(s, "Space Tourism launched! Revenue scales with milestones.");
        } else {
            s.spaceTourismActive = false;
            addNews(s, "Space Tourism program ended.");
        }
        return ActionResult.ok(s);
    }

    // --- Digital Currency ---

    private static void tickDigitalCurrency(GameState s) {
        if (!s.digitalCurrencyActive) return;
        s.corruption = Math.max(0, s.corruption - 2);
        s.player().gdp += 400_000L;
        s.civilLiberties = Math.max(0, s.civilLiberties - 2);
    }

    public static ActionResult toggleDigitalCurrency(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        if (!s.digitalCurrencyActive) {
            long cost = 7_000_000L;
            if (p.treasury < cost) return ActionResult.fail(s, "Need $7M");
            p.treasury -= cost;
            s.digitalCurrencyActive = true;
            addNews(s, "National digital currency launched. Corruption -2/mo, GDP +$400K/mo, civil liberties -2/mo.");
        } else {
            s.digitalCurrencyActive = false;
            p.approval = clamp(p.approval + 2, 0, 100);
            addNews(s, "Digital currency repealed. +2 approval.");
        }
        return ActionResult.ok(s);
    }

    // --- Free Trade Zone ---

    private static void tickFreeTradeZone(GameState s) {
        if (!s.freeTradeZoneActive) return;
        s.player().gdp += 800_000L;
        s.factions.workers -= 1;
        s.factions.business += 1;
        if (s.month % 6 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, 1);
                }
            }
        }
    }

    public static ActionResult toggleFreeTradeZone(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        CountryState p = s.player();
        if (!s.freeTradeZoneActive) {
            long cost = 5_000_000L;
            if (p.treasury < cost) return ActionResult.fail(s, "Need $5M");
            p.treasury -= cost;
            s.freeTradeZoneActive = true;
            addNews(s, "Free Trade Zone designated. +$800K GDP/mo, foreign investment up, workers uneasy.");
        } else {
            s.freeTradeZoneActive = false;
            addNews(s, "Free Trade Zone closed.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 23: National Service, Offshore Banking, Energy Export, Health Insurance, Film Studio, Federal Reserve =====

    // --- National Service ---

    private static void tickNationalService(GameState s) {
        CountryState p = s.player();
        switch (s.nationalService) {
            case MANDATORY:
                p.treasury -= 1_000_000L;
                if (s.month % 12 == 0) p.military += 30;
                s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
                break;
            case VOLUNTARY:
                p.treasury -= 500_000L;
                if (s.month % 12 == 0) p.military += 15;
                s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
                break;
            default:
                break;
        }
    }

    public static ActionResult setNationalService(GameState s, NationalServiceType type) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.nationalService == type) return ActionResult.fail(s, "Already set");
        NationalServiceType old = s.nationalService;
        s.nationalService = type;
        if (type == NationalServiceType.MANDATORY) {
            s.player().approval = Math.max(0, s.player().approval - 5);
        }
        addNews(s, "National service: " + old.label + " → " + type.label + ".");
        return ActionResult.ok(s);
    }

    // --- Offshore Banking ---

    private static void tickOffshoreBanking(GameState s) {
        if (!s.offshoreBankingActive) return;
        s.player().treasury += 1_500_000L;
        s.corruption = clamp(s.corruption + 2, 0, 100);
        if (s.month % 12 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId) && cs.approval > 55) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, -3);
                }
            }
        }
    }

    public static ActionResult toggleOffshoreBanking(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.offshoreBankingActive) {
            long cost = 3_000_000L;
            if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
            s.player().treasury -= cost;
            s.offshoreBankingActive = true;
            addNews(s, "Offshore Banking Haven declared. +$1.5M/mo capital inflow, but corruption rises.");
        } else {
            s.offshoreBankingActive = false;
            addNews(s, "Offshore Banking Haven shut down.");
        }
        return ActionResult.ok(s);
    }

    // --- Energy Export ---

    private static void tickEnergyExport(GameState s) {
        if (!s.energyExportActive) { s.energyExportRevenue = 0; return; }
        long revenue = s.energyIndex * 100_000L;
        s.energyExportRevenue = revenue;
        s.player().treasury += revenue;
    }

    public static ActionResult toggleEnergyExport(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.energyExportActive) {
            if (s.energyIndex < 60) return ActionResult.fail(s, "Need energy index >= 60 (current: " + s.energyIndex + ")");
            s.energyExportActive = true;
            addNews(s, "Energy Export Program launched. Revenue scales with energy index.");
        } else {
            s.energyExportActive = false;
            addNews(s, "Energy Export Program ended.");
        }
        return ActionResult.ok(s);
    }

    // --- National Health Insurance ---

    private static void tickHealthInsurance(GameState s) {
        if (!s.healthInsuranceActive) return;
        s.player().treasury -= 3_000_000L;
        s.healthcareRating = clamp(s.healthcareRating + 2, 0, 100);
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
    }

    public static ActionResult toggleHealthInsurance(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.healthInsuranceActive) {
            s.healthInsuranceActive = true;
            addNews(s, "Universal Health Insurance enacted. $3M/mo, healthcare rises, +approval.");
        } else {
            s.healthInsuranceActive = false;
            s.player().approval = Math.max(0, s.player().approval - 6);
            addNews(s, "Health Insurance defunded. -6 approval.");
        }
        return ActionResult.ok(s);
    }

    // --- Propaganda Film Studio ---

    private static void tickFilmStudio(GameState s) {
        if (!s.filmStudioBuilt) return;
        s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
        s.civilLiberties = Math.max(0, s.civilLiberties - 2);
        if (s.month % 12 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId) && cs.approval > 60) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, -1);
                }
            }
        }
    }

    public static ActionResult buildFilmStudio(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.filmStudioBuilt) return ActionResult.fail(s, "Already built");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $4M");
        s.player().treasury -= cost;
        s.filmStudioBuilt = true;
        addNews(s, "State Film Studio built. +2 cultural influence/mo, +1 approval/mo, civil liberties erode.");
        return ActionResult.ok(s);
    }

    // --- Federal Reserve ---

    private static void tickFederalReserve(GameState s) {
        if (!s.federalReserveEstablished) return;
        // Auto-stabilize inflation toward 20
        if (s.inflation > 22) s.inflation -= 2;
        else if (s.inflation < 18) s.inflation += 2;
        else if (s.inflation > 20) s.inflation -= 1;
        else if (s.inflation < 20) s.inflation += 1;
    }

    public static ActionResult establishFederalReserve(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.federalReserveEstablished) return ActionResult.fail(s, "Already established");
        long cost = 6_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $6M");
        s.player().treasury -= cost;
        s.federalReserveEstablished = true;
        addNews(s, "Federal Reserve established. Inflation auto-stabilizes. Loan rates -1%. Permanent.");
        return ActionResult.ok(s);
    }

    // ===== Round 24: Immunity Scandal, Agri Subsidy, Cyber Ring, Monument, Refugee Integration, Sanction Coalition =====

    // --- Diplomatic Immunity Scandal ---

    private static void maybeDiplomaticImmunityScandal(GameState s, Random rng) {
        if (!s.diplomaticImmunityGranted) return;
        if (rng.nextInt(100) >= 8) return; // 8% chance
        GameEvent ev = new GameEvent();
        ev.id = "immunity-scandal-" + s.month;
        ev.kind = EventKind.SCANDAL;
        ev.month = s.month;
        ev.title = "Diplomatic Immunity Abuse";
        ev.body = "A foreign diplomat protected by immunity committed a serious crime. Public demands action.";
        ev.choices.add(new EventChoice("Extradite (break immunity)").approval(5).relAll(-3));
        ev.choices.add(new EventChoice("Cover it up").approval(-6).treasury(-500_000));
        ev.choices.add(new EventChoice("Public apology").approval(-2));
        s.pendingEvents.add(ev);
    }

    // --- Agricultural Subsidy ---

    private static void tickAgriSubsidy(GameState s) {
        if (!s.agriSubsidyActive) return;
        s.player().treasury -= 1_500_000L;
        s.foodSecurity = clamp(s.foodSecurity + 3, 0, 100);
        s.factions.workers += 1;
    }

    public static ActionResult toggleAgriSubsidy(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.agriSubsidyActive) {
            s.agriSubsidyActive = true;
            addNews(s, "Agricultural subsidies enacted. Food security +3/mo, workers pleased. $1.5M/mo.");
        } else {
            s.agriSubsidyActive = false;
            s.factions.workers -= 5;
            addNews(s, "Agricultural subsidies cut. Farmer unrest, workers faction -5.");
        }
        return ActionResult.ok(s);
    }

    // --- Cyber Espionage Ring ---

    private static void tickCyberEspionageRing(GameState s, Random rng) {
        if (!s.cyberEspionageRingActive) return;
        if (s.cyberDefenseLevel < 2) { s.cyberEspionageRingActive = false; return; }
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            if (s.relations.get(s.playerCountryId, cs.country.id) < -30) {
                long stolen = 200_000L;
                cs.treasury -= stolen;
                s.player().treasury += stolen;
                if (rng.nextInt(100) < 10) {
                    s.relations.adjust(s.playerCountryId, cs.country.id, -5);
                    addNews(s, "Cyber espionage ring detected by " + cs.country.name + "! Relations -5.");
                }
            }
        }
    }

    public static ActionResult toggleCyberEspionageRing(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.cyberDefenseLevel < 2) return ActionResult.fail(s, "Need Cyber Defense Level 2+");
        s.cyberEspionageRingActive = !s.cyberEspionageRingActive;
        addNews(s, s.cyberEspionageRingActive
                ? "Cyber espionage ring activated. Stealing from hostile nations."
                : "Cyber espionage ring deactivated.");
        return ActionResult.ok(s);
    }

    // --- National Monument ---

    private static void tickMonument(GameState s) {
        if (!s.monumentBuilt) return;
        s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
    }

    public static ActionResult buildMonument(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.monumentBuilt) return ActionResult.fail(s, "Already built");
        long cost = 8_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $8M");
        s.player().treasury -= cost;
        s.monumentBuilt = true;
        s.player().approval = clamp(s.player().approval + 5, 0, 100);
        addNews(s, "National Monument erected! +5 approval, +3 cultural influence/mo, +15 legacy score.");
        return ActionResult.ok(s);
    }

    // --- Refugee Integration ---

    public static ActionResult integrateRefugees(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.refugeeCamps.isEmpty()) return ActionResult.fail(s, "No refugee camps");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        int count = s.refugeeCamps.size();
        s.refugeeCamps.clear();
        s.refugeesIntegrated += count;
        s.playerPopulation += count * 500_000L;
        s.player().gdp += count * 200_000L;
        s.player().approval = clamp(s.player().approval + 2, 0, 100);
        addNews(s, count + " refugee camp(s) integrated into workforce. +population, +GDP, no more camp upkeep.");
        return ActionResult.ok(s);
    }

    // --- Trade Sanctions Coalition ---

    private static void tickSanctionCoalition(GameState s) {
        Iterator<String> it = s.sanctionCoalitionTargets.iterator();
        while (it.hasNext()) {
            String targetId = it.next();
            CountryState target = s.countries.get(targetId);
            if (target == null) { it.remove(); continue; }
            target.gdp -= SANCTION_TARGET_GDP_DRAIN * 3;
            target.approval = Math.max(0, target.approval - 2);
        }
    }

    public static ActionResult formSanctionCoalition(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.sanctionCoalitionTargets.contains(targetId)) return ActionResult.fail(s, "Already sanctioning");
        int allyCount = 0;
        for (String id : s.countries.keySet()) {
            if (!id.equals(s.playerCountryId) && !id.equals(targetId)
                    && s.relations.get(s.playerCountryId, id) > 20) allyCount++;
        }
        if (allyCount < 3) return ActionResult.fail(s, "Need 3+ allied nations (rel>20)");
        s.sanctionCoalitionTargets.add(targetId);
        s.relations.adjust(s.playerCountryId, targetId, -20);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Sanctions coalition formed against " + (t != null ? t.country.name : targetId) + " with " + allyCount + " allies. 3x GDP drain.");
        return ActionResult.ok(s);
    }

    public static ActionResult liftSanctionCoalition(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.sanctionCoalitionTargets.remove(targetId)) return ActionResult.fail(s, "No coalition against them");
        s.relations.adjust(s.playerCountryId, targetId, 5);
        addNews(s, "Sanctions coalition lifted.");
        return ActionResult.ok(s);
    }

    // ===== Round 25: War Bonds, Climate Engineering, Public Housing, Mercenaries, Gifts, Lottery Jackpot =====

    // --- War Bonds ---

    private static void tickWarBonds(GameState s) {
        if (s.warBondDebtRemaining <= 0) return;
        if (!s.wars.isEmpty()) return; // repayment paused during war
        long payment = Math.min(s.warBondDebtRemaining, s.warBondDebtRemaining / Math.max(1, s.warBondRepayMonths));
        s.player().treasury -= payment;
        s.warBondDebtRemaining -= payment;
        s.warBondRepayMonths = Math.max(0, s.warBondRepayMonths - 1);
        if (s.warBondDebtRemaining <= 0) {
            s.warBondsIssued = 0;
            addNews(s, "All war bonds fully repaid.");
        }
    }

    public static ActionResult issueWarBonds(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.wars.isEmpty()) return ActionResult.fail(s, "Can only issue during wartime");
        if (s.warBondsIssued >= 3) return ActionResult.fail(s, "Max 3 bond issues");
        s.warBondsIssued++;
        s.player().treasury += 5_000_000L;
        s.warBondDebtRemaining += 6_500_000L;
        s.warBondRepayMonths = 24;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        s.nationalDebt += 6_500_000L;
        addNews(s, "War Bonds issued (#" + s.warBondsIssued + "). +$5M now, owe $6.5M after war. +3 patriotism.");
        return ActionResult.ok(s);
    }

    // --- Climate Engineering ---

    public static ActionResult activateClimateEngineering(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.climateEngineeringActive) return ActionResult.fail(s, "Already active");
        long cost = 10_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $10M");
        s.player().treasury -= cost;
        s.climateEngineeringActive = true;
        s.currentWeather = Weather.CLEAR;
        // Damage relations with climate accord members
        for (String memberId : s.climateAccordMembers) {
            if (!memberId.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, memberId, -10);
            }
        }
        addNews(s, "Climate Engineering activated. Weather permanently CLEAR. Accord members furious.");
        return ActionResult.ok(s);
    }

    // --- Public Housing ---

    private static void tickPublicHousing(GameState s) {
        if (s.publicHousingLevel <= 0) return;
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
        s.factions.workers += 1;
    }

    public static ActionResult upgradePublicHousing(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.publicHousingLevel >= 3) return ActionResult.fail(s, "Max level");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $4M");
        s.player().treasury -= cost;
        s.publicHousingLevel++;
        addNews(s, "Public Housing upgraded to Level " + s.publicHousingLevel + ". +approval, workers happy, rebellion reduced.");
        return ActionResult.ok(s);
    }

    // --- Mercenary Army ---

    private static void tickMercenaries(GameState s) {
        Iterator<Integer> it = s.mercenaryContracts.iterator();
        while (it.hasNext()) {
            int expiry = it.next();
            if (s.month >= expiry) {
                it.remove();
                s.player().military = Math.max(0, s.player().military - 50);
                addNews(s, "Mercenary contract expired. -50 military.");
            }
        }
    }

    public static ActionResult hireMercenaries(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.mercenaryContracts.size() >= 2) return ActionResult.fail(s, "Max 2 contracts");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
        s.player().treasury -= cost;
        s.mercenaryContracts.add(s.month + 12);
        s.player().military += 50;
        addNews(s, "Mercenaries hired! +50 military for 12 months. Contract #" + s.mercenaryContracts.size());
        return ActionResult.ok(s);
    }

    // --- Diplomatic Gift ---

    public static ActionResult sendDiplomaticGift(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        Integer lastGift = s.giftCooldowns.get(targetId);
        if (lastGift != null && s.month - lastGift < 6)
            return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - lastGift)) + " months");
        s.player().treasury -= cost;
        s.giftCooldowns.put(targetId, s.month);
        s.relations.adjust(s.playerCountryId, targetId, 10);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Luxury gift sent to " + (t != null ? t.country.name : targetId) + ". +10 relations.");
        return ActionResult.ok(s);
    }

    // --- Lottery Jackpot Event ---

    private static void maybeLotteryJackpot(GameState s, Random rng) {
        if (!s.lotteryActive) return;
        if (rng.nextInt(100) >= 5) return;
        GameEvent ev = new GameEvent();
        ev.id = "jackpot-" + s.month;
        ev.kind = EventKind.ECON_BOOM;
        ev.month = s.month;
        ev.title = "Mega Lottery Jackpot!";
        ev.body = "A record-breaking jackpot has been won. The nation is buzzing with excitement.";
        ev.choices.add(new EventChoice("Award it fairly").approval(8));
        ev.choices.add(new EventChoice("Rig it — pocket $3M").treasury(3_000_000).approval(-3));
        ev.choices.add(new EventChoice("Split it as public fund").treasury(1_500_000).approval(4));
        s.pendingEvents.add(ev);
    }

    // ===== Round 26: Bunker, Veterans, Assassination, Reserve Corps, Debt-Nature, Tech Ban =====

    // --- Underground Bunker ---

    public static ActionResult buildBunker(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.bunkerBuilt) return ActionResult.fail(s, "Bunker already built");
        long cost = 12_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $12M");
        s.player().treasury -= cost;
        s.bunkerBuilt = true;
        addNews(s, "Underground bunker constructed. Survives one doomsday catastrophe.");
        return ActionResult.ok(s);
    }

    // --- Veterans Affairs ---

    private static void tickVeteransAffairs(GameState s) {
        if (s.warsFoughtTotal == 0) return;
        if (s.veteransFundingActive) {
            s.player().treasury -= s.warsFoughtTotal * 1_000_000L;
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            if (s.month % 6 == 0) {
                addNews(s, "Veterans protest lack of funding! -2 approval.");
            }
        }
    }

    public static ActionResult toggleVeteransFunding(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.veteransFundingActive = !s.veteransFundingActive;
        addNews(s, s.veteransFundingActive
                ? "Veterans funding activated. $" + s.warsFoughtTotal + "M/mo for " + s.warsFoughtTotal + " war(s)."
                : "Veterans funding cut. Expect unrest.");
        return ActionResult.ok(s);
    }

    // --- Covert Assassination ---

    public static ActionResult covertAssassination(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $5M");
        if (s.month - s.lastAssassinationAttemptMonth < 24)
            return ActionResult.fail(s, "Cooldown: " + (24 - (s.month - s.lastAssassinationAttemptMonth)) + " months");
        CountryState target = s.countries.get(targetId);
        if (target == null) return ActionResult.fail(s, "Unknown target");
        s.player().treasury -= cost;
        s.lastAssassinationAttemptMonth = s.month;
        Random rng = new Random(s.month * 41L + targetId.hashCode());
        int roll = rng.nextInt(100);
        if (roll < 25) {
            // Success
            target.military = Math.max(0, (int)(target.military * 0.7));
            target.gdp = (long)(target.gdp * 0.7);
            target.approval = clamp(target.approval - 20, 0, 100);
            addNews(s, "Covert operation against " + target.country.name + " succeeded. Target nation destabilized.");
        } else if (roll < 65) {
            // Fail quietly
            addNews(s, "Covert operation against " + target.country.name + " failed. No trace left.");
        } else {
            // Caught
            s.relations.adjust(s.playerCountryId, targetId, -40);
            s.player().approval = Math.max(0, s.player().approval - 10);
            addNews(s, "EXPOSED: Assassination attempt on " + target.country.name + "'s leader! Relations destroyed, -10 approval.");
            if (rng.nextInt(100) < 50) {
                s.wars.add(new War(targetId, s.month));
                addNews(s, target.country.name + " declares war in retaliation!");
            }
        }
        return ActionResult.ok(s);
    }

    // --- National Reserve Corps ---

    public static ActionResult buildReserveCorps(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.reserveCorpsBuilt) return ActionResult.fail(s, "Already built");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.reserveCorpsBuilt = true;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "National Reserve Corps established. Disaster damage -50%. +3 approval.");
        return ActionResult.ok(s);
    }

    // --- Debt-for-Nature Swap ---

    public static ActionResult debtNatureSwap(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.nationalDebt < 10_000_000L) return ActionResult.fail(s, "Need at least $10M national debt");
        if (s.month - s.lastDebtNatureSwapMonth < 24)
            return ActionResult.fail(s, "Cooldown: " + (24 - (s.month - s.lastDebtNatureSwapMonth)) + " months");
        s.nationalDebt -= 10_000_000L;
        s.pollution = Math.max(0, s.pollution - 15);
        s.lastDebtNatureSwapMonth = s.month;
        for (String memberId : s.climateAccordMembers) {
            if (!memberId.equals(s.playerCountryId)) {
                s.relations.adjust(s.playerCountryId, memberId, 5);
            }
        }
        addNews(s, "Debt-for-Nature swap: $10M debt converted to environmental action. Pollution -15, accord allies pleased.");
        return ActionResult.ok(s);
    }

    // --- Technology Export Ban ---

    private static void tickTechExportBans(GameState s) {
        for (String targetId : s.techExportBans) {
            s.player().gdp -= 500_000L;
        }
    }

    public static ActionResult toggleTechExportBan(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.techExportBans.contains(targetId)) {
            s.techExportBans.remove(targetId);
            CountryState t = s.countries.get(targetId);
            addNews(s, "Tech export ban on " + (t != null ? t.country.name : targetId) + " lifted.");
        } else {
            if (s.techExportBans.size() >= 3) return ActionResult.fail(s, "Max 3 bans");
            s.techExportBans.add(targetId);
            s.relations.adjust(s.playerCountryId, targetId, -10);
            CountryState t = s.countries.get(targetId);
            addNews(s, "Tech export ban on " + (t != null ? t.country.name : targetId) + ". Their research slows, your GDP -$500K/mo.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 27: Succession, Intl Court, Stockpile, Maintenance Fund, Boycott, Cyber Insurance =====

    // --- Succession Planning ---

    private static void tickSuccessor(GameState s) {
        if (s.successor == null) return;
        CountryState p = s.player();
        switch (s.successor) {
            case MILITARY: if (s.month % 12 == 0) p.military += 10; break;
            case DIPLOMAT:
                if (s.month % 12 == 0) {
                    for (CountryState cs : s.countries.values()) {
                        if (!cs.country.id.equals(s.playerCountryId))
                            s.relations.adjust(s.playerCountryId, cs.country.id, 5);
                    }
                }
                break;
            case ECONOMIST: p.gdp += 500_000L; break;
            case POPULIST: p.approval = clamp(p.approval + 1, 0, 100); break;
        }
        if (s.hasHeir) p.approval = clamp(p.approval + 1, 0, 100); // heir bonus
    }

    public static ActionResult appointSuccessor(GameState s, SuccessorType type) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.successorUsed) return ActionResult.fail(s, "Successor already used (one save per game)");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.successor = type;
        addNews(s, "Vice President appointed: " + type.label + ". " + type.description);
        return ActionResult.ok(s);
    }

    // --- International Court ---

    public static ActionResult fileCourtCase(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        if (s.month - s.lastCourtCaseMonth < 12)
            return ActionResult.fail(s, "Cooldown: " + (12 - (s.month - s.lastCourtCaseMonth)) + " months");
        s.player().treasury -= cost;
        s.lastCourtCaseMonth = s.month;
        CountryState t = s.countries.get(targetId);
        String tName = t != null ? t.country.name : targetId;
        Random rng = new Random(s.month * 53L + targetId.hashCode());
        if (rng.nextInt(100) < 60) {
            s.player().treasury += 5_000_000L;
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId) && !cs.country.id.equals(targetId))
                    s.relations.adjust(s.playerCountryId, cs.country.id, 3);
            }
            s.relations.adjust(s.playerCountryId, targetId, -10);
            addNews(s, "International Court ruled in your favor vs " + tName + "! +$5M reparations.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "Court case vs " + tName + " dismissed. -3 approval from embarrassment.");
        }
        return ActionResult.ok(s);
    }

    // --- Resource Stockpile ---

    public static ActionResult buyStockpile(GameState s, String commodityName) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        int total = 0;
        for (int v : s.resourceStockpile.values()) total += v;
        if (total >= 10) return ActionResult.fail(s, "Stockpile full (10 units max)");
        long price = 1_000_000L; // simplified flat price
        if (s.player().treasury < price) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= price;
        s.resourceStockpile.put(commodityName, s.resourceStockpile.getOrDefault(commodityName, 0) + 1);
        addNews(s, "Stockpiled 1 unit of " + commodityName + ". Total: " + (total + 1) + "/10.");
        return ActionResult.ok(s);
    }

    public static ActionResult sellStockpile(GameState s, String commodityName) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        int held = s.resourceStockpile.getOrDefault(commodityName, 0);
        if (held <= 0) return ActionResult.fail(s, "None in stockpile");
        long price = 1_200_000L + (s.marketIndex - 1000) * 500L; // price scales with market
        s.player().treasury += price;
        s.resourceStockpile.put(commodityName, held - 1);
        addNews(s, "Sold 1 " + commodityName + " from stockpile for $" + (price / 1_000_000) + "." + ((price % 1_000_000) / 100_000) + "M.");
        return ActionResult.ok(s);
    }

    // --- Maintenance Fund ---

    private static void tickMaintenanceFund(GameState s) {
        if (!s.maintenanceFundActive) return;
        s.player().treasury -= 1_000_000L;
    }

    public static ActionResult toggleMaintenanceFund(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.maintenanceFundActive = !s.maintenanceFundActive;
        addNews(s, s.maintenanceFundActive
                ? "Infrastructure Maintenance Fund activated. $1M/mo — buildings never decay."
                : "Maintenance Fund deactivated. Buildings may decay.");
        return ActionResult.ok(s);
    }

    // --- Diplomatic Boycott ---

    private static void tickDiplomaticBoycotts(GameState s) {
        for (String targetId : s.diplomaticBoycotts) {
            CountryState t = s.countries.get(targetId);
            if (t != null) {
                t.approval = Math.max(0, t.approval - 1);
            }
        }
    }

    public static ActionResult toggleDiplomaticBoycott(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.diplomaticBoycotts.contains(targetId)) {
            s.diplomaticBoycotts.remove(targetId);
            s.relations.adjust(s.playerCountryId, targetId, 3);
            addNews(s, "Diplomatic boycott lifted.");
        } else {
            if (s.diplomaticBoycotts.size() >= 2) return ActionResult.fail(s, "Max 2 boycotts");
            s.diplomaticBoycotts.add(targetId);
            s.relations.adjust(s.playerCountryId, targetId, -5);
            CountryState t = s.countries.get(targetId);
            s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
            addNews(s, "Boycotting " + (t != null ? t.country.name : targetId) + "'s events. Their approval erodes.");
        }
        return ActionResult.ok(s);
    }

    // --- Cyber Insurance ---

    private static void tickCyberInsurance(GameState s) {
        if (!s.cyberInsuranceActive) return;
        s.player().treasury -= 1_000_000L;
    }

    public static ActionResult toggleCyberInsurance(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.cyberInsuranceActive = !s.cyberInsuranceActive;
        addNews(s, s.cyberInsuranceActive
                ? "Cyber Insurance policy purchased. $1M/mo — covers 80% of cyber attack losses."
                : "Cyber Insurance cancelled.");
        return ActionResult.ok(s);
    }

    // ===== Round 28: Campaign Fund, Firewall, Route Sabotage, Gold Standard, Aid Agency, Stimulus =====

    // --- Election Campaign Fund ---

    public static ActionResult investCampaignFund(GameState s, long amount) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (amount < 1_000_000 || amount > 5_000_000) return ActionResult.fail(s, "Invest $1-5M");
        if (s.player().treasury < amount) return ActionResult.fail(s, "Insufficient funds");
        s.player().treasury -= amount;
        s.campaignFundInvested += amount;
        int bonus = (int)(s.campaignFundInvested / 1_000_000) * 5;
        addNews(s, "Campaign fund: invested $" + (amount / 1_000_000) + "M. Total bonus: +" + bonus + "% at election.");
        return ActionResult.ok(s);
    }

    // --- National Firewall ---

    private static void tickNationalFirewall(GameState s) {
        if (!s.nationalFirewallActive) return;
        s.civilLiberties = Math.max(0, s.civilLiberties - 3);
        s.player().gdp -= 300_000L;
    }

    public static ActionResult toggleNationalFirewall(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.nationalFirewallActive) {
            long cost = 6_000_000L;
            if (s.player().treasury < cost) return ActionResult.fail(s, "Need $6M");
            s.player().treasury -= cost;
            s.nationalFirewallActive = true;
            addNews(s, "National Firewall erected. Events -30%, cyber block +20%. Civil liberties erode.");
        } else {
            s.nationalFirewallActive = false;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "National Firewall dismantled. +3 approval, internet restored.");
        }
        return ActionResult.ok(s);
    }

    // --- Trade Route Sabotage ---

    public static ActionResult sabotageTradeRoutes(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!atWarWith(s, targetId)) return ActionResult.fail(s, "Must be at war");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        Integer last = s.sabotageCooldowns.get(targetId);
        if (last != null && s.month - last < 12) return ActionResult.fail(s, "Cooldown: " + (12 - (s.month - last)) + "mo");
        s.player().treasury -= cost;
        s.sabotageCooldowns.put(targetId, s.month);
        CountryState t = s.countries.get(targetId);
        if (t != null) {
            t.gdp -= t.gdp / 10;
            t.treasury -= 2_000_000L;
        }
        addNews(s, "Trade routes of " + (t != null ? t.country.name : targetId) + " sabotaged! -10% GDP, -$2M treasury.");
        return ActionResult.ok(s);
    }

    // --- Gold Standard ---

    private static void tickGoldStandard(GameState s) {
        if (!s.goldStandardActive) return;
        s.inflation = 0;
        s.player().gdp -= 200_000L;
    }

    public static ActionResult toggleGoldStandard(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.goldStandardActive) {
            int goldHeld = s.resourceStockpile.getOrDefault("GOLD", 0);
            if (goldHeld < 3) return ActionResult.fail(s, "Need 3+ gold stockpile units (have " + goldHeld + ")");
            s.goldStandardActive = true;
            addNews(s, "Gold Standard adopted. Inflation locked at 0%. GDP growth slows. Cannot sell gold.");
        } else {
            s.goldStandardActive = false;
            s.inflation = clamp(s.inflation + 10, 0, 100);
            addNews(s, "Gold Standard abandoned. Inflation spike +10.");
        }
        return ActionResult.ok(s);
    }

    // --- International Aid Agency ---

    private static void tickAidAgency(GameState s) {
        if (!s.aidAgencyActive) return;
        s.player().treasury -= 1_500_000L;
        s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
        if (s.month % 6 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId))
                    s.relations.adjust(s.playerCountryId, cs.country.id, 2);
            }
        }
    }

    public static ActionResult toggleAidAgency(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.aidAgencyActive = !s.aidAgencyActive;
        addNews(s, s.aidAgencyActive
                ? "International Aid Agency established. $1.5M/mo — relations + culture + legacy."
                : "Aid Agency disbanded.");
        return ActionResult.ok(s);
    }

    // --- Emergency Stimulus ---

    private static void tickStimulus(GameState s) {
        if (s.month >= s.stimulusEndMonth && s.stimulusEndMonth > 0) {
            s.stimulusEndMonth = 0;
            addNews(s, "Emergency stimulus expired. GDP returns to normal.");
        }
    }

    public static ActionResult emergencyStimulus(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastStimulusMonth < 24) return ActionResult.fail(s, "Cooldown: " + (24 - (s.month - s.lastStimulusMonth)) + "mo");
        long cost = 8_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $8M");
        s.player().treasury -= cost;
        s.lastStimulusMonth = s.month;
        s.stimulusEndMonth = s.month + 6;
        s.player().gdp = s.player().gdp * 120 / 100;
        s.player().approval = clamp(s.player().approval + 5, 0, 100);
        s.nationalDebt += cost;
        addNews(s, "Emergency Stimulus! GDP +20% for 6 months, +5 approval. $8M added to national debt.");
        return ActionResult.ok(s);
    }

    // ===== Round 29: Martial Law, Asteroid Mining, Cultural Exchange, National ID, FDI, Presidential Library =====

    // --- Martial Law ---

    private static void tickMartialLaw(GameState s) {
        if (!s.martialLawActive) return;
        s.player().approval = Math.max(0, s.player().approval - 3);
        s.civilLiberties = Math.max(0, s.civilLiberties - 5);
        s.factions.workers -= 1;
        s.factions.intellectuals -= 1;
        s.factions.business -= 1;
        if (s.activeRebellion != null) {
            s.activeRebellion.strength = Math.max(0, s.activeRebellion.strength - 15);
            if (s.activeRebellion.strength <= 0) {
                s.activeRebellion = null;
                addNews(s, "Martial law crushed the rebellion.");
            }
        }
        if (s.month - s.martialLawStartMonth >= 12) {
            s.martialLawActive = false;
            s.player().approval = Math.max(0, s.player().approval - 10);
            addNews(s, "Martial law expired after 12 months. Permanent -10 approval scar.");
        }
    }

    public static ActionResult declareMartialLaw(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.martialLawActive) return ActionResult.fail(s, "Already active");
        s.martialLawActive = true;
        s.martialLawStartMonth = s.month;
        addNews(s, "MARTIAL LAW declared. Military controls streets. Rebellion suppressed. Heavy costs.");
        return ActionResult.ok(s);
    }

    public static ActionResult endMartialLaw(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.martialLawActive) return ActionResult.fail(s, "Not active");
        s.martialLawActive = false;
        s.player().approval = Math.max(0, s.player().approval - 5);
        addNews(s, "Martial law lifted. -5 approval from aftermath.");
        return ActionResult.ok(s);
    }

    // --- Asteroid Mining ---

    private static void tickAsteroidMining(GameState s) {
        if (s.asteroidMiningLaunched && !s.asteroidMiningProducing && s.month >= s.asteroidMiningCompleteMonth) {
            s.asteroidMiningProducing = true;
            addNews(s, "Asteroid mining operation is now producing! +$3M/mo permanently.");
        }
        if (s.asteroidMiningProducing) {
            s.player().treasury += 3_000_000L;
        }
    }

    public static ActionResult launchAsteroidMining(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.asteroidMiningLaunched) return ActionResult.fail(s, "Already launched");
        if (s.spaceMilestonesCompleted.size() < 3) return ActionResult.fail(s, "Need 3+ space milestones");
        long cost = 15_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $15M");
        s.player().treasury -= cost;
        s.asteroidMiningLaunched = true;
        s.asteroidMiningCompleteMonth = s.month + 18;
        addNews(s, "Asteroid Mining Initiative launched! $15M invested. Producing in 18 months.");
        return ActionResult.ok(s);
    }

    // --- Cultural Exchange ---

    public static ActionResult culturalExchange(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K");
        Integer last = s.culturalExchangeCooldowns.get(targetId);
        if (last != null && s.month - last < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - last)) + "mo");
        s.player().treasury -= cost;
        s.culturalExchangeCooldowns.put(targetId, s.month);
        s.relations.adjust(s.playerCountryId, targetId, 5);
        s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Cultural exchange with " + (t != null ? t.country.name : targetId) + ". +5 relations, +2 culture.");
        return ActionResult.ok(s);
    }

    // --- National ID System ---

    private static void tickNationalId(GameState s) {
        if (!s.nationalIdBuilt) return;
        s.corruption = Math.max(0, s.corruption - 2);
        s.player().gdp += 500_000L;
        s.civilLiberties = Math.max(0, s.civilLiberties - 2);
    }

    public static ActionResult buildNationalId(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.nationalIdBuilt) return ActionResult.fail(s, "Already built");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $4M");
        s.player().treasury -= cost;
        s.nationalIdBuilt = true;
        addNews(s, "National ID System implemented. Corruption -2/mo, GDP +$500K/mo. Civil liberties -2/mo. Permanent.");
        return ActionResult.ok(s);
    }

    // --- Foreign Direct Investment ---

    private static void tickFdi(GameState s) {
        if (!s.fdiPolicyActive) return;
        s.player().gdp += 1_000_000L;
        s.factions.workers -= 1;
        s.pollution = clamp(s.pollution + 2, 0, 100);
    }

    public static ActionResult toggleFdi(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.fdiPolicyActive = !s.fdiPolicyActive;
        addNews(s, s.fdiPolicyActive
                ? "FDI policy opened. +$1M GDP/mo. Workers uneasy, pollution rises."
                : "FDI policy closed. Foreign investment withdraws.");
        return ActionResult.ok(s);
    }

    // --- Presidential Library ---

    private static void tickPresidentialLibrary(GameState s) {
        if (!s.presidentialLibraryBuilt) return;
        s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
    }

    public static ActionResult buildPresidentialLibrary(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.presidentialLibraryBuilt) return ActionResult.fail(s, "Already built");
        if (s.month < 120) return ActionResult.fail(s, "Available after 10 years in office (month 120)");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $5M");
        s.player().treasury -= cost;
        s.presidentialLibraryBuilt = true;
        addNews(s, "Presidential Library built! +20 legacy score, +5 cultural influence/mo. Your legacy is preserved.");
        return ActionResult.ok(s);
    }

    // ===== Round 30: Convention, Arms Factory, Doomsday Vault, Crypto Mining, Hotline, Retirement Fund =====

    // --- Constitutional Convention ---

    private static void tickConvention(GameState s) {
        if (!s.conventionCalled || s.conventionReform != null) return;
        if (s.month >= s.conventionCompleteMonth) {
            addNews(s, "Constitutional Convention concluded! Choose a reform on the Governance screen.");
        }
    }

    public static ActionResult callConvention(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.conventionCalled) return ActionResult.fail(s, "Already called (once per game)");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
        s.player().treasury -= cost;
        s.conventionCalled = true;
        s.conventionCompleteMonth = s.month + 12;
        addNews(s, "Constitutional Convention called! Deliberation takes 12 months.");
        return ActionResult.ok(s);
    }

    public static ActionResult chooseReform(GameState s, ConstitutionalReform reform) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.conventionCalled) return ActionResult.fail(s, "No convention called");
        if (s.conventionReform != null) return ActionResult.fail(s, "Reform already chosen");
        if (s.month < s.conventionCompleteMonth) return ActionResult.fail(s, "Convention still deliberating");
        s.conventionReform = reform;
        switch (reform) {
            case EXTEND_TERM:
                s.maxGameMonthsExtension = 48;
                addNews(s, "Constitutional reform: Term extended by 4 years!");
                break;
            case ABOLISH_ELECTIONS:
                s.electionsAbolished = true;
                s.civilLiberties = Math.max(0, s.civilLiberties - 10);
                addNews(s, "Constitutional reform: Elections abolished. -10 civil liberties.");
                break;
            case BILL_OF_RIGHTS:
                s.civilLiberties = clamp(s.civilLiberties + 25, 0, 100);
                addNews(s, "Constitutional reform: Bill of Rights enshrined. +25 civil liberties, +5 legacy.");
                break;
        }
        return ActionResult.ok(s);
    }

    // --- Arms Manufacturing ---

    private static void tickArmsFactory(GameState s) {
        if (!s.armsFactoryActive) return;
        s.player().treasury += 2_000_000L;
        if (s.month % 12 == 0) s.doomsdayClock = clamp(s.doomsdayClock + 1, 0, 12);
    }

    public static ActionResult toggleArmsFactory(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.armsFactoryActive) {
            long cost = 8_000_000L;
            if (s.player().treasury < cost) return ActionResult.fail(s, "Need $8M");
            s.player().treasury -= cost;
            s.armsFactoryActive = true;
            addNews(s, "Arms factory built! +$2M/mo. Doomsday +1/yr. Peace Prize disqualified.");
        } else {
            s.armsFactoryActive = false;
            addNews(s, "Arms factory shut down.");
        }
        return ActionResult.ok(s);
    }

    // --- Doomsday Vault ---

    private static void tickDoomsdayVault(GameState s) {
        if (!s.doomsdayVaultBuilt) return;
        if (s.foodSecurity < 20) {
            s.foodSecurity = 40;
            s.doomsdayVaultBuilt = false;
            addNews(s, "DOOMSDAY VAULT activated! Food security restored to 40. Vault consumed — must rebuild.");
        }
    }

    public static ActionResult buildDoomsdayVault(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.doomsdayVaultBuilt) return ActionResult.fail(s, "Already built");
        long cost = 6_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $6M");
        s.player().treasury -= cost;
        s.doomsdayVaultBuilt = true;
        addNews(s, "Doomsday Vault built. Auto-restores food security if it drops below 20. +5 legacy.");
        return ActionResult.ok(s);
    }

    // --- Crypto Mining ---

    private static void tickCryptoMining(GameState s) {
        if (!s.cryptoMiningActive) return;
        long revenue = s.energyIndex * 50_000L;
        s.player().treasury += revenue;
        s.pollution = clamp(s.pollution + 3, 0, 100);
    }

    public static ActionResult toggleCryptoMining(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.cryptoMiningActive) {
            if (s.energyIndex < 50) return ActionResult.fail(s, "Need energy index >= 50 (have " + s.energyIndex + ")");
            s.cryptoMiningActive = true;
            addNews(s, "Crypto mining activated. Revenue scales with energy index. Pollution +3/mo.");
        } else {
            s.cryptoMiningActive = false;
            addNews(s, "Crypto mining deactivated.");
        }
        return ActionResult.ok(s);
    }

    // --- Crisis Hotline ---

    public static ActionResult activateCrisisHotline(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastHotlineMonth < 12) return ActionResult.fail(s, "Cooldown: " + (12 - (s.month - s.lastHotlineMonth)) + "mo");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.lastHotlineMonth = s.month;
        s.hotlineProtectionEndMonth = s.month + 6;
        addNews(s, "Crisis hotline established! AI nations cannot declare war for 6 months.");
        return ActionResult.ok(s);
    }

    // --- Retirement Fund ---

    private static void tickRetirementFund(GameState s) {
        if (!s.retirementFundActive) return;
        s.player().treasury -= 2_000_000L;
        s.retirementFundMonthsInvested++;
    }

    public static ActionResult toggleRetirementFund(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.retirementFundActive = !s.retirementFundActive;
        addNews(s, s.retirementFundActive
                ? "Retirement Fund activated. $2M/mo invested. +3 legacy per year invested."
                : "Retirement Fund contributions paused.");
        return ActionResult.ok(s);
    }

    // ===== Round 31: Alien Signal, World Government, Economic Union, Memoir, Broadcast, Mega Summit =====

    // --- Alien Signal ---

    private static void maybeAlienSignal(GameState s, Random rng) {
        if (s.alienSignalReceived || s.month < 180) return;
        if (rng.nextInt(100) >= 5) return;
        s.alienSignalReceived = true;
        GameEvent ev = new GameEvent();
        ev.id = "alien-signal-" + s.month;
        ev.kind = EventKind.TECH_BREAKTHROUGH;
        ev.month = s.month;
        ev.title = "ALIEN SIGNAL DETECTED";
        ev.body = "Deep space arrays have detected an intelligent signal from beyond our solar system. The world watches.";
        ev.choices.add(new EventChoice("Research ($20M)").treasury(-20_000_000));
        ev.choices.add(new EventChoice("Broadcast peace ($5M)").treasury(-5_000_000).approval(5).relAll(15));
        ev.choices.add(new EventChoice("Weaponize ($10M)").treasury(-10_000_000).military(100));
        s.pendingEvents.add(ev);
    }

    // --- World Government ---

    private static void tickWorldGovernment(GameState s) {
        if (!s.worldGovernmentActive) return;
        s.player().gdp += 2_000_000L;
        // Relations floor at 50
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId)) {
                int rel = s.relations.get(s.playerCountryId, cs.country.id);
                if (rel < 50) s.relations.set(s.playerCountryId, cs.country.id, 50);
            }
        }
    }

    public static ActionResult proposeWorldGovernment(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.worldGovernmentAttempted) return ActionResult.fail(s, "Already attempted (once per game)");
        if (s.embassies.size() < 15) return ActionResult.fail(s, "Need 15+ embassies (have " + s.embassies.size() + ")");
        if (s.culturalInfluence < 70) return ActionResult.fail(s, "Need cultural influence > 70 (have " + s.culturalInfluence + ")");
        long cost = 10_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $10M");
        s.player().treasury -= cost;
        s.worldGovernmentAttempted = true;
        int yesVotes = 0;
        int totalVoters = 0;
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            totalVoters++;
            if (s.relations.get(s.playerCountryId, cs.country.id) > 30) yesVotes++;
        }
        if (yesVotes > totalVoters / 2) {
            s.worldGovernmentActive = true;
            addNews(s, "WORLD GOVERNMENT established! " + yesVotes + "/" + totalVoters + " voted yes. +50 legacy, relations floor at 50, +$2M GDP/mo.");
        } else {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId))
                    s.relations.adjust(s.playerCountryId, cs.country.id, -20);
            }
            addNews(s, "World Government proposal REJECTED. " + yesVotes + "/" + totalVoters + " voted. Relations damaged.");
        }
        return ActionResult.ok(s);
    }

    // --- Economic Union ---

    private static void tickEconomicUnion(GameState s) {
        if (!s.economicUnionActive) return;
        s.player().gdp += s.player().gdp * 5 / 100; // +5% GDP (in addition to trade bloc bonuses)
        s.playerPopulation += 10_000; // migration inflow
    }

    public static ActionResult upgradeToEconomicUnion(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.tradeBloc == null) return ActionResult.fail(s, "Need a trade bloc first");
        if (s.economicUnionActive) return ActionResult.fail(s, "Already an economic union");
        long cost = 8_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $8M");
        s.player().treasury -= cost;
        s.economicUnionActive = true;
        addNews(s, "Trade bloc upgraded to Economic Union! +15% GDP, free movement, shared defense.");
        return ActionResult.ok(s);
    }

    // --- Presidential Memoir ---

    public static ActionResult writeMemoir(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.memoirWritten) return ActionResult.fail(s, "Already written");
        if (s.month < 60) return ActionResult.fail(s, "Available after 5 years in office");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.memoirWritten = true;
        int bonus = s.achievements.size() * 2 + s.month / 12;
        addNews(s, "Presidential Memoir published! Legacy bonus: +" + bonus + " (achievements × 2 + years).");
        return ActionResult.ok(s);
    }

    // --- Emergency Broadcast System ---

    public static ActionResult buildEmergencyBroadcast(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.emergencyBroadcastBuilt) return ActionResult.fail(s, "Already built");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
        s.player().treasury -= cost;
        s.emergencyBroadcastBuilt = true;
        addNews(s, "Emergency Broadcast System built. Disaster damage -25%. Early warnings active.");
        return ActionResult.ok(s);
    }

    // --- Summit of the Century ---

    public static ActionResult hostMegaSummit(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.megaSummitHeld) return ActionResult.fail(s, "Already held (once per game)");
        if (s.embassies.size() < 10) return ActionResult.fail(s, "Need 10+ embassies");
        long cost = 15_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $15M");
        s.player().treasury -= cost;
        s.megaSummitHeld = true;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId))
                s.relations.adjust(s.playerCountryId, cs.country.id, 5);
        }
        s.culturalInfluence = clamp(s.culturalInfluence + 10, 0, 100);
        s.player().approval = clamp(s.player().approval + 8, 0, 100);
        s.monthlyTourismRevenue += 3_000_000;
        addNews(s, "SUMMIT OF THE CENTURY! All nations attended. +5 relations, +10 culture, +8 approval, +$3M tourism.");
        return ActionResult.ok(s);
    }

    // ===== Round 32: Space Colony, Nuclear Disarmament, Corruption Chain, Royal Heir, Global Health, Time Capsule =====

    // --- Space Colony ---

    private static void tickSpaceColony(GameState s) {
        if (s.spaceColonyLaunched && !s.spaceColonyProducing && s.month >= s.spaceColonyCompleteMonth) {
            s.spaceColonyProducing = true;
            addNews(s, "SPACE COLONY operational! Humanity's first permanent settlement. +$5M/mo, +50 legacy.");
        }
        if (s.spaceColonyProducing) {
            s.player().treasury += 5_000_000L;
            s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
        }
    }

    public static ActionResult launchSpaceColony(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.spaceColonyLaunched) return ActionResult.fail(s, "Already launched");
        if (!s.asteroidMiningProducing) return ActionResult.fail(s, "Need asteroid mining operational first");
        long cost = 25_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $25M");
        s.player().treasury -= cost;
        s.spaceColonyLaunched = true;
        s.spaceColonyCompleteMonth = s.month + 24;
        addNews(s, "SPACE COLONY launched! $25M invested. Operational in 24 months.");
        return ActionResult.ok(s);
    }

    // --- Nuclear Disarmament ---

    public static ActionResult proposeNuclearDisarmament(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.nukeDisarmamentSigned) return ActionResult.fail(s, "Already signed");
        if (s.nukes < 5) return ActionResult.fail(s, "Need 5+ nukes to have leverage (have " + s.nukes + ")");
        boolean allAgree = true;
        for (CountryState cs : s.countries.values()) {
            if (cs.country.id.equals(s.playerCountryId)) continue;
            if (s.relations.get(s.playerCountryId, cs.country.id) < 40) {
                allAgree = false;
                break;
            }
        }
        if (!allAgree) return ActionResult.fail(s, "All nations must have relations > 40 with you");
        s.nukeDisarmamentSigned = true;
        s.nukes = 0;
        s.nuclearStrikeUsedThisGame = true; // prevent future strikes
        s.doomsdayClock = Math.min(s.doomsdayClock, 2);
        s.player().approval = clamp(s.player().approval + 10, 0, 100);
        addNews(s, "NUCLEAR DISARMAMENT TREATY signed! All nukes destroyed. Doomsday clock → 2. +30 legacy. Historic peace.");
        return ActionResult.ok(s);
    }

    // --- Corruption Investigation Chain ---

    private static void maybeCorruptionInvestigation(GameState s) {
        if (s.corruption <= 60) { s.corruptionInvestigationStage = 0; return; }
        if (s.month % 6 != 0) return;
        if (s.corruptionInvestigationStage == 0 && s.corruption > 60) {
            s.corruptionInvestigationStage = 1;
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "CORRUPTION INQUIRY: Media investigates government corruption. -3 approval.");
        } else if (s.corruptionInvestigationStage == 1 && s.corruption > 55) {
            s.corruptionInvestigationStage = 2;
            s.player().approval = Math.max(0, s.player().approval - 5);
            s.player().treasury -= 2_000_000L;
            addNews(s, "FORMAL INVESTIGATION: Parliament launches corruption probe. -5 approval, -$2M legal costs.");
        } else if (s.corruptionInvestigationStage == 2 && s.corruption > 50) {
            s.corruptionInvestigationStage = 3;
            addNews(s, "IMPEACHMENT THREAT: Corruption above 50 triggers impeachment proceedings!");
            s.gameOver = true;
            s.gameOverReason = "Impeached due to chronic corruption (corruption > 50 through 3 investigation stages).";
        }
    }

    // --- Royal Heir ---

    private static void maybeRoyalHeir(GameState s, Random rng) {
        if (s.hasHeir || s.marriagePartnerId == null) return;
        if (s.month % 12 != 0) return;
        if (rng.nextInt(100) < 20) {
            s.hasHeir = true;
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            addNews(s, "A royal heir is born! +5 approval. Heir provides +2 approval/mo and assassination protection.");
        }
    }

    // --- Global Health Initiative ---

    private static void tickGlobalHealth(GameState s) {
        if (!s.globalHealthActive) return;
        s.player().treasury -= 2_000_000L;
        s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
        if (s.month % 4 == 0) {
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId))
                    s.relations.adjust(s.playerCountryId, cs.country.id, 1);
            }
        }
    }

    public static ActionResult toggleGlobalHealth(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.globalHealthActive) {
            if (s.pandemicPrepLevel < 3) return ActionResult.fail(s, "Need Pandemic Prep Level 3");
            if (s.healthcareRating < 80) return ActionResult.fail(s, "Need healthcare rating >= 80 (have " + s.healthcareRating + ")");
            s.globalHealthActive = true;
            addNews(s, "Global Health Initiative launched! $2M/mo. +relations, +culture, +10 legacy.");
        } else {
            s.globalHealthActive = false;
            addNews(s, "Global Health Initiative disbanded.");
        }
        return ActionResult.ok(s);
    }

    // --- Time Capsule ---

    public static ActionResult buryTimeCapsule(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.timeCapsuleCount >= 3) return ActionResult.fail(s, "Max 3 capsules");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.timeCapsuleCount++;
        addNews(s, "Time Capsule #" + s.timeCapsuleCount + " buried. +3 legacy at game end.");
        return ActionResult.ok(s);
    }

    // ===== Round 33: Amnesty, Terraform, Disaster Fund, Cultural Revolution, Referendum, Doomsday Override =====

    // --- Amnesty Program ---

    public static ActionResult grantAmnesty(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.amnestyGranted) return ActionResult.fail(s, "Already granted (once per game)");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.amnestyGranted = true;
        s.civilLiberties = clamp(s.civilLiberties + 15, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100);
        s.player().approval = Math.max(0, s.player().approval - 5);
        s.factions.military -= 3;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId) && cs.approval > 50)
                s.relations.adjust(s.playerCountryId, cs.country.id, 8);
        }
        addNews(s, "AMNESTY: Political prisoners freed. +15 liberties, +8 democratic relations. Hardliners angry.");
        return ActionResult.ok(s);
    }

    // --- Terraforming ---

    private static void tickTerraform(GameState s) {
        if (s.terraformLaunched && !s.terraformComplete && s.month >= s.terraformCompleteMonth) {
            s.terraformComplete = true;
            addNews(s, "TERRAFORMING COMPLETE! Humanity has transformed a new world. +100 legacy, +$8M/mo.");
        }
        if (s.terraformComplete) {
            s.player().treasury += 8_000_000L;
            s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100);
        }
    }

    public static ActionResult launchTerraform(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.terraformLaunched) return ActionResult.fail(s, "Already launched");
        if (!s.spaceColonyProducing) return ActionResult.fail(s, "Need operational space colony");
        long cost = 50_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $50M");
        s.player().treasury -= cost;
        s.terraformLaunched = true;
        s.terraformCompleteMonth = s.month + 36;
        addNews(s, "TERRAFORMING INITIATIVE launched! $50M. Completion in 36 months. The ultimate project.");
        return ActionResult.ok(s);
    }

    // --- National Disaster Fund ---

    public static ActionResult fillDisasterFund(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.disasterFundFilled) return ActionResult.fail(s, "Fund already filled");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $5M");
        s.player().treasury -= cost;
        s.disasterFundFilled = true;
        addNews(s, "Disaster Fund filled with $5M. Next disaster auto-resolved at no cost.");
        return ActionResult.ok(s);
    }

    // --- Cultural Revolution ---

    public static ActionResult attemptCulturalRevolution(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.culturalRevolutionAttempted) return ActionResult.fail(s, "Already attempted (once per game)");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $5M");
        s.player().treasury -= cost;
        s.culturalRevolutionAttempted = true;
        Random rng = new Random(s.month * 67L);
        if (rng.nextInt(100) < 50) {
            s.culturalInfluence = clamp(s.culturalInfluence + 30, 0, 100);
            s.player().approval = clamp(s.player().approval + 10, 0, 100);
            addNews(s, "CULTURAL REVOLUTION succeeded! +30 culture, +10 approval. A new era dawns.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 20);
            s.culturalInfluence = Math.max(0, s.culturalInfluence - 10);
            if (s.activeRebellion == null) s.activeRebellion = new Rebellion(40);
            addNews(s, "CULTURAL REVOLUTION failed! -20 approval, -10 culture. Rebellion sparked.");
        }
        return ActionResult.ok(s);
    }

    // --- National Referendum ---

    public static ActionResult holdReferendum(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastReferendumMonth < 24) return ActionResult.fail(s, "Cooldown: " + (24 - (s.month - s.lastReferendumMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.lastReferendumMonth = s.month;
        s.civilLiberties = clamp(s.civilLiberties + 5, 0, 100);
        if (s.player().approval > 50) {
            s.player().approval = clamp(s.player().approval + 8, 0, 100);
            addNews(s, "REFERENDUM: Citizens vote confidence! +8 approval mandate. +5 civil liberties.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 8);
            addNews(s, "REFERENDUM: Citizens vote NO confidence. -8 approval. +5 civil liberties.");
        }
        return ActionResult.ok(s);
    }

    // --- Doomsday Override ---

    public static ActionResult doomsdayOverride(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.doomsdayOverrideUsed) return ActionResult.fail(s, "Already used (once per game)");
        if (s.doomsdayClock < 10) return ActionResult.fail(s, "Clock must be >= 10 (currently " + s.doomsdayClock + ")");
        long cost = 20_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $20M");
        s.player().treasury -= cost;
        s.doomsdayOverrideUsed = true;
        s.doomsdayClock = 4;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId))
                s.relations.adjust(s.playerCountryId, cs.country.id, 10);
        }
        addNews(s, "DOOMSDAY OVERRIDE: $20M emergency global intervention. Clock → 4. +10 relations with all.");
        return ActionResult.ok(s);
    }

    // ===== Round 34: Double Agents, Climate Catastrophe, Trade Wars, Festival, Citizen Protection =====

    // --- Double Agents ---

    private static void tickDoubleAgents(GameState s, Random rng) {
        if (s.doubleAgents.isEmpty()) return;
        if (s.month % 3 != 0) return;
        for (String agentSource : s.doubleAgents) {
            CountryState target = s.countries.get(agentSource);
            if (target == null) continue;
            s.intelReports.add(new IntelReport(agentSource, s.month,
                    "Double agent: " + target.country.name + " mil=" + target.military
                            + " treas=$" + (target.treasury / 1_000_000) + "M appr=" + target.approval + "%"));
        }
    }

    // --- Climate Catastrophe ---

    private static void maybeClimateCatastrophe(GameState s) {
        if (s.climateCatastropheOccurred) return;
        if (s.pollution > 80) {
            s.consecutiveHighPollutionMonths++;
        } else {
            s.consecutiveHighPollutionMonths = 0;
        }
        if (s.consecutiveHighPollutionMonths >= 12) {
            s.climateCatastropheOccurred = true;
            for (CountryState cs : s.countries.values()) {
                cs.gdp = cs.gdp * 90 / 100;
            }
            s.foodSecurity = Math.max(0, s.foodSecurity - 20);
            s.player().approval = Math.max(0, s.player().approval - 10);
            addNews(s, "CLIMATE CATASTROPHE! Pollution > 80 for 12 months. All GDP -10%, food -20, approval -10.");
        }
    }

    // --- Trade Wars ---

    private static void tickTradeWars(GameState s) {
        Iterator<String> it = s.tradeWarTargets.iterator();
        while (it.hasNext()) {
            String targetId = it.next();
            CountryState target = s.countries.get(targetId);
            if (target == null) { it.remove(); continue; }
            s.player().gdp -= 1_000_000L;
            long targetLoss = s.player().gdp > target.gdp ? 500_000L : 1_500_000L;
            target.gdp -= targetLoss;
        }
    }

    public static ActionResult declareTradeWar(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.tradeWarTargets.contains(targetId)) return ActionResult.fail(s, "Already in trade war");
        if (s.tradeWarTargets.size() >= 3) return ActionResult.fail(s, "Max 3 trade wars");
        s.tradeWarTargets.add(targetId);
        s.relations.adjust(s.playerCountryId, targetId, -15);
        CountryState t = s.countries.get(targetId);
        addNews(s, "TRADE WAR declared on " + (t != null ? t.country.name : targetId) + "! Both sides lose GDP.");
        return ActionResult.ok(s);
    }

    public static ActionResult endTradeWar(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.tradeWarTargets.remove(targetId)) return ActionResult.fail(s, "No trade war");
        s.relations.adjust(s.playerCountryId, targetId, 5);
        addNews(s, "Trade war ended. Relations recovering.");
        return ActionResult.ok(s);
    }

    // --- Annual Festival ---

    public static ActionResult holdFestival(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastFestivalMonth < 12) return ActionResult.fail(s, "One festival per year. " + (12 - (s.month - s.lastFestivalMonth)) + "mo cooldown.");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K");
        s.player().treasury -= cost;
        s.lastFestivalMonth = s.month;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
        s.monthlyTourismRevenue += 200_000;
        addNews(s, "National Festival celebrated! +3 approval, +1 culture, tourism boost.");
        return ActionResult.ok(s);
    }

    // --- Citizen Protection Abroad ---

    private static void tickCitizenProtection(GameState s) {
        if (!s.citizenProtectionActive) return;
        s.player().treasury -= 1_500_000L;
    }

    public static ActionResult toggleCitizenProtection(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.citizenProtectionActive = !s.citizenProtectionActive;
        addNews(s, s.citizenProtectionActive
                ? "Citizen Protection Abroad activated. $1.5M/mo. Assassination chance -40%, +10% defense."
                : "Citizen Protection Abroad cancelled.");
        return ActionResult.ok(s);
    }

    // ===== Round 35: Titles, Spy Immunity, Pop Boom, Cabinet Meeting, Propaganda Blitz, Legacy Speech =====

    // --- Endgame Titles ---

    private static void computeTitles(GameState s) {
        s.endgameTitles.clear();
        if (s.warsDeclaredByPlayer == 0 && s.wars.isEmpty()) s.endgameTitles.add("Peacemaker");
        if (s.warsWonByPlayer >= 5) s.endgameTitles.add("Conqueror");
        if (s.player().treasury > 100_000_000L) s.endgameTitles.add("Tycoon");
        if (s.terraformComplete) s.endgameTitles.add("Visionary");
        if (s.civilLiberties < 10) s.endgameTitles.add("Tyrant");
        if (s.player().approval > 90) s.endgameTitles.add("Beloved");
        if (s.worldGovernmentActive) s.endgameTitles.add("Unifier");
        if (s.nukeDisarmamentSigned) s.endgameTitles.add("Disarmer");
        if (s.spaceColonyProducing) s.endgameTitles.add("Star President");
        if (s.legacyScore > 500) s.endgameTitles.add("Legendary");
        if (s.endgameTitles.isEmpty()) s.endgameTitles.add("President");
    }

    // --- Population Boom ---

    private static void maybePopulationBoom(GameState s, Random rng) {
        if (s.foodSecurity < 80 || s.healthcareRating < 80) return;
        if (s.month % 12 != 0) return;
        if (rng.nextInt(100) >= 10) return;
        long growth = s.playerPopulation / 10;
        s.playerPopulation += growth;
        s.player().gdp += growth / 20;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "BABY BOOM! Population +" + (growth / 1_000_000) + "M. GDP and approval up.");
    }

    // --- Emergency Cabinet Meeting ---

    public static ActionResult emergencyCabinetMeeting(GameState s, int choice) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCabinetMeetingMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastCabinetMeetingMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.lastCabinetMeetingMonth = s.month;
        switch (choice) {
            case 0:
                s.player().treasury += 3_000_000L;
                addNews(s, "Emergency cabinet: Economy stabilized. +$3M emergency funds.");
                break;
            case 1:
                s.player().military += 30;
                addNews(s, "Emergency cabinet: Military mobilized. +30 military.");
                break;
            case 2:
                s.player().approval = clamp(s.player().approval + 5, 0, 100);
                addNews(s, "Emergency cabinet: Public rally. +5 approval.");
                break;
            default:
                return ActionResult.fail(s, "Invalid choice");
        }
        return ActionResult.ok(s);
    }

    // --- Propaganda Blitz ---

    private static void tickPropagandaBlitz(GameState s) {
        if (!s.propagandaBlitzActive) return;
        s.player().approval = clamp(s.player().approval + 2, 0, 100);
        if (s.month >= s.propagandaBlitzEndMonth) {
            s.propagandaBlitzActive = false;
            addNews(s, "Propaganda blitz campaign ended.");
        }
    }

    public static ActionResult launchPropagandaBlitz(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.propagandaBlitzActive) return ActionResult.fail(s, "Already running");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
        s.player().treasury -= cost;
        s.propagandaBlitzActive = true;
        s.propagandaBlitzEndMonth = s.month + 3;
        addNews(s, "PROPAGANDA BLITZ! +2 approval/mo for 3 months.");
        return ActionResult.ok(s);
    }

    // --- Legacy Speech ---

    public static ActionResult giveLegacySpeech(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.legacySpeechGiven) return ActionResult.fail(s, "Already given");
        int maxMonths = MAX_GAME_MONTHS + s.maxGameMonthsExtension;
        if (s.month < maxMonths - 12) return ActionResult.fail(s, "Available in final 12 months of presidency");
        s.legacySpeechGiven = true;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        addNews(s, "FINAL LEGACY SPEECH delivered to the nation. +3 approval, +5 legacy.");
        return ActionResult.ok(s);
    }

    // ===== Round 36: Surrender, Economic Espionage, Bankruptcy Protection, Diplomatic Recall, Super Draw =====

    // --- Surrender ---

    public static ActionResult surrenderWar(GameState s, String opponentId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        War found = null;
        for (War w : s.wars) if (w.opponentId.equals(opponentId)) { found = w; break; }
        if (found == null) return ActionResult.fail(s, "Not at war");
        if (found.playerWarScore > -50) return ActionResult.fail(s, "War score must be < -50 to surrender");
        s.wars.remove(found);
        s.relations.adjust(s.playerCountryId, opponentId, -10);
        s.player().approval = Math.max(0, s.player().approval - 10);
        s.legacyScore = Math.max(0, s.legacyScore - 15);
        CountryState t = s.countries.get(opponentId);
        addNews(s, "SURRENDERED to " + (t != null ? t.country.name : opponentId) + ". -10 approval, -15 legacy. Military preserved.");
        return ActionResult.ok(s);
    }

    // --- Economic Espionage ---

    private static void tickEconEspionage(GameState s) {
        Iterator<java.util.Map.Entry<String, Integer>> it = s.econEspionageBoosts.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<String, Integer> entry = it.next();
            if (s.month >= entry.getValue()) {
                it.remove();
                addNews(s, "Economic espionage boost expired.");
            } else {
                s.player().gdp += 1_000_000L;
            }
        }
    }

    public static ActionResult launchEconEspionage(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
        if (s.month - s.lastEconEspionageMonth < 18) return ActionResult.fail(s, "Cooldown: " + (18 - (s.month - s.lastEconEspionageMonth)) + "mo");
        s.player().treasury -= cost;
        s.lastEconEspionageMonth = s.month;
        s.econEspionageBoosts.put(targetId, s.month + 12);
        Random rng = new Random(s.month * 79L + targetId.hashCode());
        if (rng.nextInt(100) < 25) {
            s.relations.adjust(s.playerCountryId, targetId, -30);
            addNews(s, "Economic espionage CAUGHT! -30 relations. GDP boost still active.");
        } else {
            addNews(s, "Trade secrets stolen — +$1M GDP/mo for 12 months.");
        }
        return ActionResult.ok(s);
    }

    // --- Bankruptcy Protection ---

    private static void tickBankruptcyProtection(GameState s) {
        if (s.bankruptcyProtectionActive && s.month >= s.bankruptcyProtectionEndMonth) {
            s.bankruptcyProtectionActive = false;
            addNews(s, "Bankruptcy protection expired. Normal spending resumes.");
        }
        if (!s.bankruptcyProtectionActive && s.player().treasury < -30_000_000L) {
            s.bankruptcyProtectionActive = true;
            s.bankruptcyProtectionEndMonth = s.month + 6;
            addNews(s, "BANKRUPTCY PROTECTION activated. Upkeep frozen for 6 months. No new spending allowed.");
        }
    }

    // --- Diplomatic Recall ---

    public static ActionResult recallAmbassador(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.recalledAmbassadors.contains(targetId)) return ActionResult.fail(s, "Already recalled");
        s.recalledAmbassadors.add(targetId);
        s.embassies.remove(targetId);
        s.relations.adjust(s.playerCountryId, targetId, -10);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Ambassador recalled from " + (t != null ? t.country.name : targetId) + ". Strong diplomatic signal. -10 relations.");
        return ActionResult.ok(s);
    }

    public static ActionResult restoreAmbassador(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.recalledAmbassadors.remove(targetId)) return ActionResult.fail(s, "Not recalled");
        s.embassies.add(targetId);
        s.relations.adjust(s.playerCountryId, targetId, 5);
        addNews(s, "Ambassador restored. Relations recovering.");
        return ActionResult.ok(s);
    }

    // --- Super Lottery Draw ---

    public static ActionResult superLotteryDraw(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.lotteryActive) return ActionResult.fail(s, "Lottery not active");
        if (s.month - s.lastSuperDrawMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastSuperDrawMonth)) + "mo");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.lastSuperDrawMonth = s.month;
        s.player().treasury += 5_000_000L;
        Random rng = new Random(s.month * 89L);
        if (rng.nextInt(100) < 5) {
            s.player().approval = Math.max(0, s.player().approval - 5);
            addNews(s, "SUPER DRAW: $5M revenue! But rigging scandal — -5 approval.");
        } else {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "SUPER DRAW: $5M revenue! Public excitement. +2 approval.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 37: Debt Jubilee, Secret Treaty, Recession, AI Lab, Peace Renegotiate, Legacy Preview =====

    // --- Debt Jubilee ---

    public static ActionResult debtJubilee(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.debtJubileeUsed) return ActionResult.fail(s, "Already used (once per game)");
        if (s.nationalDebt <= 0) return ActionResult.fail(s, "No debt to forgive");
        s.debtJubileeUsed = true;
        s.nationalDebt = 0;
        s.warBondDebtRemaining = 0;
        s.jubileeNoLoanUntilMonth = s.month + 24;
        s.creditRating = CreditRating.values()[CreditRating.values().length - 1];
        s.player().approval = clamp(s.player().approval + 10, 0, 100);
        addNews(s, "DEBT JUBILEE! All national debt forgiven. +10 approval. Credit rating tanked. No loans for 24 months.");
        return ActionResult.ok(s);
    }

    // --- Secret Treaty ---

    private static void tickSecretTreaty(GameState s, Random rng) {
        if (s.secretAllyId == null) return;
        if (s.month % 12 == 0 && rng.nextInt(100) < 10) {
            CountryState ally = s.countries.get(s.secretAllyId);
            String name = ally != null ? ally.country.name : s.secretAllyId;
            s.secretAllyId = null;
            s.player().approval = Math.max(0, s.player().approval - 5);
            addNews(s, "SECRET TREATY with " + name + " EXPOSED! -5 approval. Alliance dissolved.");
        }
    }

    public static ActionResult formSecretTreaty(GameState s, String allyId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.secretAllyId != null) return ActionResult.fail(s, "Already have a secret ally");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        if (s.relations.get(s.playerCountryId, allyId) < 30) return ActionResult.fail(s, "Need relations > 30");
        s.player().treasury -= cost;
        s.secretAllyId = allyId;
        s.secretTreatyMonth = s.month;
        CountryState ally = s.countries.get(allyId);
        addNews(s, "Secret treaty formed with " + (ally != null ? ally.country.name : allyId) + ". They'll aid you if attacked.");
        return ActionResult.ok(s);
    }

    // --- Economic Recession ---

    private static void tickRecession(GameState s) {
        long currentGdp = s.player().gdp;
        if (currentGdp < s.lastGdpSnapshot) {
            s.consecutiveGdpDropMonths++;
        } else {
            s.consecutiveGdpDropMonths = 0;
            if (s.recessionActive) {
                s.recessionActive = false;
                addNews(s, "Recession over. GDP is rising again.");
            }
        }
        s.lastGdpSnapshot = currentGdp;
        if (s.consecutiveGdpDropMonths >= 6 && !s.recessionActive) {
            s.recessionActive = true;
            s.player().approval = Math.max(0, s.player().approval - 5);
            s.player().treasury -= 2_000_000L;
            s.factions.workers -= 3;
            s.factions.business -= 3;
            addNews(s, "ECONOMIC RECESSION! GDP falling for 6+ months. -5 approval, -$2M, factions angry.");
        }
    }

    // --- AI Research Lab ---

    private static void tickAiLab(GameState s) {
        if (!s.aiLabBuilt) return;
        s.player().treasury += 2_000_000L;
        s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
        s.factions.workers -= 1;
    }

    public static ActionResult buildAiLab(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.aiLabBuilt) return ActionResult.fail(s, "Already built");
        if (!s.player().researched.contains("ai")) return ActionResult.fail(s, "Requires AI tech");
        long cost = 10_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $10M");
        s.player().treasury -= cost;
        s.aiLabBuilt = true;
        addNews(s, "AI Research Lab built! +$2M/mo, +edu. Workers displaced.");
        return ActionResult.ok(s);
    }

    // --- Peace Renegotiation ---

    private static void tickPeaceWindows(GameState s) {
        Iterator<java.util.Map.Entry<String, Integer>> it = s.peaceRenegotiationWindows.entrySet().iterator();
        while (it.hasNext()) {
            if (s.month - it.next().getValue() > 12) it.remove();
        }
    }

    public static ActionResult renegotiatePeace(GameState s, String opponentId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        Integer victoryMonth = s.peaceRenegotiationWindows.get(opponentId);
        if (victoryMonth == null) return ActionResult.fail(s, "No renegotiation window");
        if (s.month - victoryMonth > 12) return ActionResult.fail(s, "Window expired");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.peaceRenegotiationWindows.remove(opponentId);
        s.player().treasury += 3_000_000L;
        CountryState t = s.countries.get(opponentId);
        addNews(s, "Peace renegotiated with " + (t != null ? t.country.name : opponentId) + ". +$3M extra reparations.");
        return ActionResult.ok(s);
    }

    // ===== Round 38: Debt Interest, Propaganda Counter, War Exhaustion, Golden Age, Exile Government =====

    // --- Debt Interest ---

    private static void tickDebtInterest(GameState s) {
        if (s.nationalDebt <= 0) return;
        if (s.bankruptcyProtectionActive) return;
        long interest = s.nationalDebt * 2 / 100;
        s.nationalDebt += interest;
    }

    // --- Propaganda Counter-Campaign ---

    public static ActionResult propagandaCounter(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPropCounterMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastPropCounterMonth)) + "mo");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.lastPropCounterMonth = s.month;
        s.player().approval = clamp(s.player().approval + 3, 0, 100);
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId) && cs.approval > 50)
                s.relations.adjust(s.playerCountryId, cs.country.id, 2);
        }
        addNews(s, "Counter-propaganda campaign launched. +3 approval, +2 relations with democracies.");
        return ActionResult.ok(s);
    }

    // --- War Exhaustion ---

    private static void tickWarExhaustion(GameState s) {
        if (s.wars.isEmpty()) return;
        int longestWar = 0;
        for (War w : s.wars) {
            int dur = s.month - w.startedMonth;
            if (dur > longestWar) longestWar = dur;
        }
        if (longestWar >= 24) {
            s.player().approval = Math.max(0, s.player().approval - 2);
            s.player().treasury -= 500_000L;
            if (s.month % 6 == 0) addNews(s, "War exhaustion: prolonged war (" + (longestWar / 12) + "+ yrs) drains the nation. -2 approval/mo.");
        } else if (longestWar >= 12) {
            s.player().approval = Math.max(0, s.player().approval - 1);
            s.player().treasury -= 500_000L;
        }
    }

    // --- Golden Age ---

    private static void tickGoldenAge(GameState s) {
        CountryState p = s.player();
        boolean conditions = p.approval > 80 && s.wars.isEmpty() && s.corruption < 20
                && p.gdp >= s.lastGdpSnapshot;
        if (conditions) {
            s.goldenAgeStreak++;
            if (s.goldenAgeStreak >= 12 && !s.goldenAgeActive) {
                s.goldenAgeActive = true;
                addNews(s, "GOLDEN AGE begins! Prosperity, peace, and popularity align. Powerful bonuses active.");
            }
        } else {
            if (s.goldenAgeActive) {
                s.goldenAgeActive = false;
                addNews(s, "The Golden Age has ended.");
            }
            s.goldenAgeStreak = 0;
        }
        if (s.goldenAgeActive) {
            p.gdp += 2_000_000L;
            p.approval = clamp(p.approval + 3, 0, 100);
            s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100);
        }
    }

    // --- Exile Government ---

    public static ActionResult formExileGovernment(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.exileGovernmentActive) return ActionResult.fail(s, "Already in exile");
        boolean losingWar = false;
        for (War w : s.wars) if (w.playerWarScore < -50) { losingWar = true; break; }
        if (!losingWar) return ActionResult.fail(s, "Only available when losing a war (score < -50)");
        s.exileGovernmentActive = true;
        s.wars.clear();
        s.player().approval = clamp(Math.max(s.player().approval, 25), 0, 100);
        s.legacyScore = Math.max(0, s.legacyScore - 30);
        addNews(s, "GOVERNMENT-IN-EXILE formed. Wars abandoned, approval stabilized at 25. -30 legacy. The fight continues.");
        return ActionResult.ok(s);
    }

    // ===== Round 39: Coalition, Strategic Reserve, Blockade, Science Prize, Diaspora Bonds, Mourning =====

    // --- Coalition Government ---

    private static void tickCoalition(GameState s) {
        if (!s.coalitionActive) return;
        s.player().approval = clamp(s.player().approval + 2, 0, 100);
        s.player().treasury -= 500_000L;
    }

    public static ActionResult toggleCoalition(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.coalitionActive) {
            int oppositionPower = 0;
            for (PoliticalParty pp : s.parties) oppositionPower += pp.power;
            if (oppositionPower < 50) return ActionResult.fail(s, "Opposition must hold >50% power (currently " + oppositionPower + "%)");
            s.coalitionActive = true;
            addNews(s, "Coalition government formed. +2 approval/mo, $500K/mo cost. Stability through compromise.");
        } else {
            s.coalitionActive = false;
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "Coalition dissolved. -3 approval.");
        }
        return ActionResult.ok(s);
    }

    // --- Strategic Reserve ---

    private static void tickStrategicReserve(GameState s) {
        if (s.strategicReserve <= 0) return;
        if ((s.recessionActive || !s.wars.isEmpty()) && s.player().treasury < 5_000_000L) {
            long deploy = Math.min(s.strategicReserve, 2_000_000L);
            s.strategicReserve -= deploy;
            s.player().treasury += deploy;
            addNews(s, "Strategic Reserve deployed $" + (deploy / 1_000_000) + "M to stabilize treasury.");
        }
    }

    public static ActionResult fundStrategicReserve(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = 10_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $10M");
        s.player().treasury -= cost;
        s.strategicReserve += cost;
        addNews(s, "Strategic Reserve funded with $10M. Auto-deploys during crises.");
        return ActionResult.ok(s);
    }

    // --- Naval Blockade ---

    private static void tickBlockades(GameState s) {
        Iterator<String> it = s.navalBlockades.iterator();
        while (it.hasNext()) {
            String targetId = it.next();
            if (!atWarWith(s, targetId)) { it.remove(); continue; }
            CountryState target = s.countries.get(targetId);
            if (target != null) target.gdp -= target.gdp * 15 / 1000; // -1.5%/mo
        }
    }

    public static ActionResult navalBlockade(GameState s, String targetId) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!atWarWith(s, targetId)) return ActionResult.fail(s, "Must be at war");
        if (s.branches.navy < 100) return ActionResult.fail(s, "Need navy > 100 (have " + s.branches.navy + ")");
        if (s.navalBlockades.contains(targetId)) return ActionResult.fail(s, "Already blockading");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
        s.player().treasury -= cost;
        s.navalBlockades.add(targetId);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Naval blockade of " + (t != null ? t.country.name : targetId) + " established. Their economy strangled.");
        return ActionResult.ok(s);
    }

    // --- Science Prize ---

    private static void tickSciencePrize(GameState s, Random rng) {
        if (!s.sciencePrizeActive) return;
        s.player().treasury -= 250_000L;
        if (s.month % 12 == 0 && rng.nextInt(100) < 40) {
            s.educationIndex = clamp(s.educationIndex + 5, 0, 100);
            addNews(s, "Science Prize breakthrough! +5 education. National innovation surges.");
        }
    }

    public static ActionResult toggleSciencePrize(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (!s.sciencePrizeActive) {
            long cost = 3_000_000L;
            if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M");
            s.player().treasury -= cost;
            s.sciencePrizeActive = true;
            addNews(s, "National Science Prize endowed. 40% annual chance of breakthrough.");
        } else {
            s.sciencePrizeActive = false;
            addNews(s, "Science Prize discontinued.");
        }
        return ActionResult.ok(s);
    }

    // --- Diaspora Bonds ---

    private static void tickDiasporaBonds(GameState s) {
        if (s.diasporaBondDebt <= 0) return;
        long payment = s.diasporaBondDebt / Math.max(1, s.diasporaBondMonths);
        s.player().treasury -= payment;
        s.diasporaBondDebt -= payment;
        s.diasporaBondMonths = Math.max(0, s.diasporaBondMonths - 1);
        if (s.diasporaBondDebt <= 0) addNews(s, "Diaspora bonds fully repaid.");
    }

    public static ActionResult sellDiasporaBonds(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.diasporaSize < 100_000) return ActionResult.fail(s, "Need a diaspora to sell bonds to");
        if (s.diasporaBondDebt > 0) return ActionResult.fail(s, "Existing bonds still being repaid");
        s.player().treasury += 4_000_000L;
        s.diasporaBondDebt = 4_400_000L; // 10% interest, cheaper than loans
        s.diasporaBondMonths = 18;
        addNews(s, "Diaspora bonds sold. +$4M now, repay $4.4M over 18 months.");
        return ActionResult.ok(s);
    }

    // --- National Mourning ---

    public static ActionResult declareMourning(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMourningMonth < 12) return ActionResult.fail(s, "Cooldown: " + (12 - (s.month - s.lastMourningMonth)) + "mo");
        s.lastMourningMonth = s.month;
        s.player().approval = clamp(s.player().approval + 5, 0, 100);
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId))
                s.relations.adjust(s.playerCountryId, cs.country.id, 3);
        }
        addNews(s, "National Mourning declared. The nation unites in solidarity. +5 approval, +3 relations.");
        return ActionResult.ok(s);
    }

    // ===== Round 40: Interactive features =====

    // --- Approval History ---

    private static void tickApprovalHistory(GameState s) {
        s.approvalHistory.add(s.player().approval);
        while (s.approvalHistory.size() > 12) s.approvalHistory.remove(0);
    }

    // --- Budget Planner ---

    private static void tickBudgetPlan(GameState s) {
        if (!s.budgetPlanSet) return;
        CountryState p = s.player();
        // Each sector gives a bonus scaled by its allocation
        p.military += s.budgetMilitaryPct / 20;            // up to +5/mo
        p.gdp += s.budgetEconomyPct * 20_000L;             // up to +2M/mo
        if (s.budgetWelfarePct > 40) p.approval = clamp(p.approval + 1, 0, 100);
        s.healthcareRating = clamp(s.healthcareRating + s.budgetWelfarePct / 50, 0, 100);
    }

    public static ActionResult setBudgetPlan(GameState s, int mil, int econ, int welfare) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (mil + econ + welfare != 100) return ActionResult.fail(s, "Allocations must total 100%");
        s.budgetMilitaryPct = mil;
        s.budgetEconomyPct = econ;
        s.budgetWelfarePct = welfare;
        s.budgetPlanSet = true;
        addNews(s, "National budget set: Military " + mil + "%, Economy " + econ + "%, Welfare " + welfare + "%.");
        return ActionResult.ok(s);
    }

    // --- Press Conference ---
    // Questions/answers are defined in UI; engine applies the chosen effect tuple.

    public static ActionResult pressConferenceAnswer(GameState s, int approvalDelta, int relAllDelta, long treasuryDelta) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        s.lastPressConfMonth = s.month;
        s.player().approval = clamp(s.player().approval + approvalDelta, 0, 100);
        s.player().treasury += treasuryDelta;
        if (relAllDelta != 0) {
            for (CountryState cs : s.countries.values())
                if (!cs.country.id.equals(s.playerCountryId))
                    s.relations.adjust(s.playerCountryId, cs.country.id, relAllDelta);
        }
        addNews(s, "Press conference held. Approval " + (approvalDelta >= 0 ? "+" : "") + approvalDelta + ".");
        return ActionResult.ok(s);
    }

    // --- Red Phone Crisis ---

    private static void maybeRedPhoneCrisis(GameState s, Random rng) {
        if (s.month < 6) return;
        if (rng.nextInt(100) >= 4) return; // ~4%/mo
        // Don't stack if a red-phone event is already pending
        for (GameEvent e : s.pendingEvents) if (e.id.startsWith("redphone-")) return;
        GameEvent ev = new GameEvent();
        ev.id = "redphone-" + s.month;
        ev.kind = EventKind.SCANDAL;
        ev.month = s.month;
        String[][] crises = {
            {"Border Incursion", "Enemy troops massed at the border. The Red Phone rings.",
                "Mobilize army (+show force)", "Negotiate (diplomatic)", "Stand down (cautious)"},
            {"Hostage Situation", "Citizens taken hostage abroad. The world watches your response.",
                "Special forces raid", "Pay ransom ($3M)", "Diplomatic pressure"},
            {"Cyber Blackout", "A massive cyberattack has crippled the power grid.",
                "Emergency response ($2M)", "Blame foreign power", "Reassure the public"},
            {"Defector Arrives", "A high-value foreign defector seeks asylum with secrets.",
                "Grant asylum (intel)", "Extradite (relations)", "Detain quietly"},
        };
        String[] c = crises[rng.nextInt(crises.length)];
        ev.title = "RED PHONE: " + c[0];
        ev.body = c[1];
        ev.choices.add(new EventChoice(c[2]).approval(4).military(10));
        ev.choices.add(new EventChoice(c[3]).treasury(-3_000_000).approval(2));
        ev.choices.add(new EventChoice(c[4]).approval(-2).relAll(2));
        s.pendingEvents.add(ev);
        addNews(s, "RED PHONE CRISIS: " + c[0] + " — immediate decision required!");
    }

    // --- State of the Union ---
    // Talking points chosen in UI; engine applies aggregated effect.

    public static ActionResult stateOfUnion(GameState s, int approvalDelta, int cultureDelta, int eduDelta, int milDelta) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSotuMonth < 12) return ActionResult.fail(s, "One address per year. " + (12 - (s.month - s.lastSotuMonth)) + "mo left.");
        s.lastSotuMonth = s.month;
        CountryState p = s.player();
        p.approval = clamp(p.approval + approvalDelta, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + cultureDelta, 0, 100);
        s.educationIndex = clamp(s.educationIndex + eduDelta, 0, 100);
        p.military += milDelta;
        addNews(s, "State of the Union delivered. The nation responds. +" + approvalDelta + " approval.");
        return ActionResult.ok(s);
    }

    // --- Interactive Foreign Aid (variable amount) ---

    public static ActionResult sendForeignAidAmount(GameState s, String targetId, long amount) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (amount < 1_000_000 || amount > 10_000_000) return ActionResult.fail(s, "Aid must be $1M-$10M");
        CountryState p = s.player();
        if (p.treasury < amount) return ActionResult.fail(s, "Insufficient funds");
        Integer last = s.foreignAidCooldowns.get(targetId);
        if (last != null && s.month - last < 12) return ActionResult.fail(s, "Aid cooldown: " + (12 - (s.month - last)) + "mo");
        p.treasury -= amount;
        s.foreignAidCooldowns.put(targetId, s.month);
        int relGain = (int)(amount / 1_000_000) * 3; // $1M = +3 relations
        s.relations.adjust(s.playerCountryId, targetId, relGain);
        s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Sent $" + (amount / 1_000_000) + "M aid to " + (t != null ? t.country.name : targetId) + ". +" + relGain + " relations.");
        return ActionResult.ok(s);
    }

    // ===== Round 41: Roulette, Battle Planner, Stock Exchange, Treaty Table, Advisor Draft, Debate =====

    // --- Policy Roulette --- returns outcome index 0..5 for UI to display
    public static int spinPolicyRoulette(GameState s) {
        if (s.gameOver) return -1;
        if (s.player().treasury < 1_000_000L) return -2;
        if (s.month - s.lastRouletteMonth < 3) return -3;
        s.player().treasury -= 1_000_000L;
        s.lastRouletteMonth = s.month;
        Random rng = new Random(System.nanoTime());
        int outcome = rng.nextInt(6);
        CountryState p = s.player();
        switch (outcome) {
            case 0: p.treasury += 5_000_000L; addNews(s, "ROULETTE: JACKPOT! +$5M windfall."); break;
            case 1: p.approval = clamp(p.approval + 8, 0, 100); addNews(s, "ROULETTE: Popular policy! +8 approval."); break;
            case 2: s.culturalInfluence = clamp(s.culturalInfluence + 10, 0, 100); addNews(s, "ROULETTE: Cultural boom! +10 influence."); break;
            case 3: addNews(s, "ROULETTE: Nothing happened. Better luck next time."); break;
            case 4: p.approval = Math.max(0, p.approval - 5); addNews(s, "ROULETTE: Backfired! -5 approval."); break;
            case 5: p.treasury -= 2_000_000L; addNews(s, "ROULETTE: Scandal! -$2M cleanup."); break;
        }
        return outcome;
    }

    // --- War Battle Planner ---
    public static int battleWinChance(GameState s, String opponentId, int armyPct, int navyPct, int airPct) {
        CountryState opp = s.countries.get(opponentId);
        if (opp == null) return 0;
        int committed = (s.branches.army * armyPct + s.branches.navy * navyPct + s.branches.airForce * airPct) / 100;
        int ratio = opp.military <= 0 ? 200 : (committed * 100) / opp.military;
        return Math.max(5, Math.min(95, ratio / 2 + 20));
    }

    public static ActionResult commitBattle(GameState s, String opponentId, int armyPct, int navyPct, int airPct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        War found = null;
        for (War w : s.wars) if (w.opponentId.equals(opponentId)) { found = w; break; }
        if (found == null) return ActionResult.fail(s, "Not at war");
        int chance = battleWinChance(s, opponentId, armyPct, navyPct, airPct);
        Random rng = new Random(System.nanoTime());
        boolean win = rng.nextInt(100) < chance;
        CountryState opp = s.countries.get(opponentId);
        if (win) {
            found.playerWarScore = Math.min(100, found.playerWarScore + 25);
            if (opp != null) opp.military = Math.max(0, opp.military - 40);
            addNews(s, "BATTLE WON vs " + (opp != null ? opp.country.name : opponentId) + "! War score +25.");
        } else {
            found.playerWarScore = Math.max(-100, found.playerWarScore - 15);
            s.branches.army = Math.max(0, s.branches.army - 20);
            addNews(s, "BATTLE LOST. War score -15, army weakened.");
        }
        return ActionResult.ok(s);
    }

    // --- Stock Exchange ---
    public static ActionResult buyStock(GameState s, int shares) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (shares <= 0) return ActionResult.fail(s, "Invalid amount");
        if (s.stockShares > 0) return ActionResult.fail(s, "Sell current position first");
        long cost = (long) shares * s.marketIndex * 1000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $" + (cost / 1_000_000) + "M");
        s.player().treasury -= cost;
        s.stockShares = shares;
        s.stockBuyPrice = s.marketIndex;
        addNews(s, "Bought " + shares + " market shares at index " + s.marketIndex + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult sellStock(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.stockShares <= 0) return ActionResult.fail(s, "No position to sell");
        long proceeds = (long) s.stockShares * s.marketIndex * 1000L;
        long basis = (long) s.stockShares * s.stockBuyPrice * 1000L;
        s.player().treasury += proceeds;
        long profit = proceeds - basis;
        addNews(s, "Sold " + s.stockShares + " shares. " + (profit >= 0 ? "Profit +$" : "Loss -$")
                + (Math.abs(profit) / 1_000_000) + "M.");
        s.stockShares = 0;
        s.stockBuyPrice = 0;
        return ActionResult.ok(s);
    }

    // --- Treaty Negotiation (with sweetener) ---
    public static int treatyAcceptChance(GameState s, String withId, int sweetenerM) {
        int rel = s.relations.get(s.playerCountryId, withId);
        int base = rel + sweetenerM * 4;
        if (s.advisors.contains(AdvisorType.FOREIGN)) base += 10;
        return Math.max(5, Math.min(95, base));
    }

    public static ActionResult negotiateTreaty(GameState s, String withId, TreatyType type, int sweetenerM) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        long cost = sweetenerM * 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $" + sweetenerM + "M for the sweetener");
        s.player().treasury -= cost;
        int chance = treatyAcceptChance(s, withId, sweetenerM);
        Random rng = new Random(System.nanoTime());
        CountryState t = s.countries.get(withId);
        if (rng.nextInt(100) < chance) {
            boolean exists = false;
            for (Treaty tr : s.treaties) if (tr.withCountryId.equals(withId) && tr.type == type) exists = true;
            if (!exists) {
                Treaty tr = new Treaty();
                tr.withCountryId = withId;
                tr.type = type;
                tr.signedMonth = s.month;
                s.treaties.add(tr);
            }
            s.relations.adjust(s.playerCountryId, withId, 10);
            addNews(s, "Treaty (" + type + ") signed with " + (t != null ? t.country.name : withId) + "! Sweetener sealed the deal.");
        } else {
            s.relations.adjust(s.playerCountryId, withId, 2);
            addNews(s, (t != null ? t.country.name : withId) + " declined the treaty. Sweetener kept some goodwill.");
        }
        return ActionResult.ok(s);
    }

    // --- Campaign Debate ---
    public static ActionResult debatePerformance(GameState s, int points) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastDebateMonth < 12) return ActionResult.fail(s, "One debate per year");
        s.lastDebateMonth = s.month;
        long fundBonus = points * 1_000_000L;
        s.campaignFundInvested += fundBonus;
        s.player().approval = clamp(s.player().approval + points, 0, 100);
        addNews(s, "Campaign debate: scored " + points + "/5. +" + points + " approval, +$" + points + "M campaign momentum.");
        return ActionResult.ok(s);
    }

    // ===== Round 42: Space Control, Hostage, Poker, Coup Night, Quiz, Parade Designer =====

    // --- Hostage Negotiation --- pressure 0..100; higher = better odds but more casualties on failure
    public static ActionResult hostageRescue(GameState s, int pressure) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastHostageMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastHostageMonth)) + "mo");
        s.lastHostageMonth = s.month;
        int success = 40 + pressure / 3 + (s.advisors.contains(AdvisorType.DEFENSE) ? 15 : 0);
        Random rng = new Random(System.nanoTime());
        if (rng.nextInt(100) < success) {
            s.player().approval = clamp(s.player().approval + 8, 0, 100);
            addNews(s, "HOSTAGES RESCUED! Decisive action pays off. +8 approval.");
        } else {
            int penalty = 5 + pressure / 10;
            s.player().approval = Math.max(0, s.player().approval - penalty);
            addNews(s, "Rescue failed — casualties. -" + penalty + " approval.");
        }
        return ActionResult.ok(s);
    }

    // --- Diplomatic Poker ---
    public static ActionResult diplomaticPoker(GameState s, String targetId, long bet, boolean bluff) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPokerMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastPokerMonth)) + "mo");
        if (s.player().treasury < bet) return ActionResult.fail(s, "Insufficient stake");
        s.lastPokerMonth = s.month;
        Random rng = new Random(System.nanoTime());
        int rel = s.relations.get(s.playerCountryId, targetId);
        // Bluffing is riskier but pays double; honest play safer
        int winChance = bluff ? 40 : 55;
        if (rng.nextInt(100) < winChance) {
            long winnings = bluff ? bet * 2 : bet;
            s.player().treasury += winnings;
            s.relations.adjust(s.playerCountryId, targetId, 5);
            addNews(s, "DIPLOMATIC POKER: You won $" + (winnings / 1_000_000) + "M and respect (+5 relations)!");
        } else {
            s.player().treasury -= bet;
            s.relations.adjust(s.playerCountryId, targetId, bluff ? -8 : -3);
            addNews(s, "DIPLOMATIC POKER: You lost $" + (bet / 1_000_000) + "M" + (bluff ? " — bluff called!" : "."));
        }
        return ActionResult.ok(s);
    }

    // --- Coup Night Defense --- actionsCorrect 0..3 reduces coup pressure
    public static ActionResult coupNightDefense(GameState s, int actionsCorrect) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.monthsUnderCoupApproval < 3) return ActionResult.fail(s, "No imminent coup");
        if (actionsCorrect >= 2) {
            s.monthsUnderCoupApproval = 0;
            s.coupNightResolved = true;
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            addNews(s, "COUP DEFEATED! Loyalists held the line. Coup risk reset, +5 approval.");
        } else {
            s.monthsUnderCoupApproval = Math.min(5, s.monthsUnderCoupApproval + 1);
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "Coup night chaos — you survived but barely. Risk rises.");
        }
        return ActionResult.ok(s);
    }

    // --- National Quiz Show --- correct 0..3
    public static ActionResult quizShow(GameState s, int correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastQuizMonth < 6) return ActionResult.fail(s, "One quiz show per 6 months");
        s.lastQuizMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        s.educationIndex = clamp(s.educationIndex + correct, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + correct, 0, 100);
        addNews(s, "National Quiz Show: " + correct + "/3 correct! +" + correct + " approval/education/culture.");
        return ActionResult.ok(s);
    }

    // --- Parade Designer ---
    public static ActionResult designerParade(GameState s, boolean military, boolean cultural, boolean fireworks) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastParadeDesignMonth < 12) return ActionResult.fail(s, "One parade per year");
        long cost = 1_000_000L;
        if (military) cost += 1_000_000L;
        if (cultural) cost += 1_000_000L;
        if (fireworks) cost += 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $" + (cost / 1_000_000) + "M");
        s.player().treasury -= cost;
        s.lastParadeDesignMonth = s.month;
        s.lastParadeMonth = s.month; // also counts as parade deterrent
        int appr = 2;
        if (military) { s.player().military += 10; appr += 1; }
        if (cultural) { s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100); appr += 2; }
        if (fireworks) { appr += 3; }
        s.player().approval = clamp(s.player().approval + appr, 0, 100);
        addNews(s, "National Parade held! +" + appr + " approval"
                + (military ? ", +10 military" : "") + (cultural ? ", +5 culture" : "") + ".");
        return ActionResult.ok(s);
    }

    // ===== Round 43: Oath, Investigation, Missile Defense, Capital, Seating, Anthem Studio =====

    // --- Inauguration Oath --- theme 0=Prosperity 1=Strength 2=Liberty 3=Unity
    public static ActionResult takeOath(GameState s, int theme) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.oathTaken) return ActionResult.fail(s, "Oath already taken");
        s.oathTaken = true;
        CountryState p = s.player();
        switch (theme) {
            case 0: p.treasury += 5_000_000L; addNews(s, "OATH of Prosperity: +$5M treasury to start."); break;
            case 1: p.military += 30; addNews(s, "OATH of Strength: +30 military to start."); break;
            case 2: s.civilLiberties = clamp(s.civilLiberties + 20, 0, 100); addNews(s, "OATH of Liberty: +20 civil liberties."); break;
            case 3: p.approval = clamp(p.approval + 8, 0, 100); addNews(s, "OATH of Unity: +8 approval."); break;
            default: return ActionResult.fail(s, "Invalid oath");
        }
        return ActionResult.ok(s);
    }

    // --- Scandal Investigation --- correct accusation
    public static ActionResult investigateScandal(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastInvestigationMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastInvestigationMonth)) + "mo");
        s.lastInvestigationMonth = s.month;
        if (correct) {
            s.corruption = Math.max(0, s.corruption - 20);
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            addNews(s, "INVESTIGATION: Culprit caught! Corruption -20, +5 approval.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "INVESTIGATION: Wrong accusation — embarrassment. -4 approval.");
        }
        return ActionResult.ok(s);
    }

    // --- Missile Defense --- intercepts 0..5
    public static ActionResult missileDefense(GameState s, int intercepts) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMissileMonth < 3) return ActionResult.fail(s, "Defense grid recharging");
        s.lastMissileMonth = s.month;
        int missed = 5 - intercepts;
        if (missed <= 0) {
            s.player().approval = clamp(s.player().approval + 6, 0, 100);
            addNews(s, "MISSILE DEFENSE: Perfect interception! All threats neutralized. +6 approval.");
        } else {
            long damage = missed * 1_500_000L;
            s.player().treasury -= damage;
            s.player().approval = Math.max(0, s.player().approval - missed * 2);
            addNews(s, "MISSILE DEFENSE: " + missed + " got through. -$" + (damage / 1_000_000) + "M, -" + (missed * 2) + " approval.");
        }
        return ActionResult.ok(s);
    }

    // --- Political Capital Allocator --- points spent (1..10), each → approval
    public static ActionResult spendPoliticalCapital(GameState s, int points) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (points < 1) return ActionResult.fail(s, "Allocate at least 1 point");
        if (s.month - s.lastCapitalMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastCapitalMonth)) + "mo");
        long cost = points * 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $" + (cost / 1_000_000.0) + "M");
        s.player().treasury -= cost;
        s.lastCapitalMonth = s.month;
        s.player().approval = clamp(s.player().approval + points, 0, 100);
        addNews(s, "Political capital spent on " + points + " citizen demands. +" + points + " approval.");
        return ActionResult.ok(s);
    }

    // --- Summit Seating Puzzle --- score 0..6 from good adjacencies
    public static ActionResult summitSeating(GameState s, int score) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSeatingMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastSeatingMonth)) + "mo");
        s.lastSeatingMonth = s.month;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId))
                s.relations.adjust(s.playerCountryId, cs.country.id, score);
        }
        s.culturalInfluence = clamp(s.culturalInfluence + score, 0, 100);
        addNews(s, "Summit seating arranged (score " + score + "/6). +" + score + " relations all, +" + score + " culture.");
        return ActionResult.ok(s);
    }

    // ===== Round 44: Lie Detector, Bomb Defusal, Resource Auction, Border Control, Nuke Sequence, IPO =====

    public static ActionResult interrogation(GameState s, boolean correctCall) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastInterrogationMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastInterrogationMonth)) + "mo");
        s.lastInterrogationMonth = s.month;
        if (correctCall) {
            s.successfulSpyOps++;
            s.intelReports.add(new IntelReport(s.playerCountryId, s.month, "Interrogation yielded actionable foreign intel."));
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "INTERROGATION: Correct read! Intel extracted, +3 approval.");
        } else {
            s.civilLiberties = Math.max(0, s.civilLiberties - 3);
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "INTERROGATION: Wrong call — innocent detained. -3 approval, -3 civil liberties.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult defuseBomb(GameState s, boolean success) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBombMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastBombMonth)) + "mo");
        s.lastBombMonth = s.month;
        if (success) {
            s.player().approval = clamp(s.player().approval + 6, 0, 100);
            addNews(s, "BOMB DEFUSED! Steady hands saved the day. +6 approval.");
        } else {
            s.player().treasury -= 3_000_000L;
            s.player().approval = Math.max(0, s.player().approval - 6);
            addNews(s, "EXPLOSION! Wrong wire cut. -$3M, -6 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resourceAuction(GameState s, long bid, long rivalBid) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastAuctionMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastAuctionMonth)) + "mo");
        if (s.player().treasury < bid) return ActionResult.fail(s, "Insufficient funds for bid");
        s.lastAuctionMonth = s.month;
        if (bid >= rivalBid) {
            s.player().treasury -= bid;
            s.player().gdp += 1_500_000L; // lucrative contract
            addNews(s, "AUCTION WON for $" + (bid / 1_000_000) + "M! +$1.5M GDP/mo contract secured.");
        } else {
            addNews(s, "AUCTION LOST — outbid at $" + (rivalBid / 1_000_000) + "M. No cost incurred.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult borderControl(GameState s, int correctCalls) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBorderMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastBorderMonth)) + "mo");
        s.lastBorderMonth = s.month;
        s.player().approval = clamp(s.player().approval + correctCalls, 0, 100);
        if (correctCalls >= 3) {
            addNews(s, "BORDER CONTROL: Flawless screening! +" + correctCalls + " approval, security tightened.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - (3 - correctCalls));
            addNews(s, "BORDER CONTROL: " + correctCalls + "/3 correct. Mistakes noted.");
        }
        return ActionResult.ok(s);
    }

    // --- National IPO --- price 1..10 vs ideal (random) determines raise
    public static ActionResult nationalIPO(GameState s, int price, int idealPrice) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.ipoCompleted) return ActionResult.fail(s, "National IPO already done (once per game)");
        s.ipoCompleted = true;
        int diff = Math.abs(price - idealPrice);
        long raise = Math.max(1_000_000L, (10 - diff) * 2_000_000L);
        s.player().treasury += raise;
        s.marketIndex += 50;
        addNews(s, "NATIONAL IPO priced at $" + price + "/share (ideal was $" + idealPrice + "). Raised $" + (raise / 1_000_000) + "M! Market +50.");
        return ActionResult.ok(s);
    }

    // ===== Round 45: Code Breaker, Vote Whip, Forecast Bet, Banquet, Triage, Gadget Lab =====

    public static ActionResult codeBreaker(GameState s, boolean cracked) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCodeBreakerMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastCodeBreakerMonth)) + "mo");
        s.lastCodeBreakerMonth = s.month;
        if (cracked) {
            s.successfulSpyOps++;
            // reveal intel on a random rival
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) {
                    s.intelReports.add(new IntelReport(cs.country.id, s.month,
                            "Decrypted cable: " + cs.country.name + " mil=" + cs.military + " treas=$" + (cs.treasury / 1_000_000) + "M"));
                    break;
                }
            }
            addNews(s, "CODE BROKEN! Enemy communications decrypted. Fresh intel acquired.");
        } else {
            addNews(s, "Cipher uncracked — the message remains a mystery.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult voteWhip(GameState s, int votesWon) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastVoteWhipMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastVoteWhipMonth)) + "mo");
        s.lastVoteWhipMonth = s.month;
        if (votesWon >= 3) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.player().gdp += 1_000_000L;
            addNews(s, "BILL PASSED with " + votesWon + "/5 votes whipped! +4 approval, economy boosted.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "Bill failed (" + votesWon + "/5 votes). -2 approval from gridlock.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult placeForecastBet(GameState s, boolean up, long stake) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.forecastBetActive) return ActionResult.fail(s, "A bet is already pending");
        if (s.player().treasury < stake) return ActionResult.fail(s, "Insufficient funds");
        s.player().treasury -= stake;
        s.forecastBetActive = true;
        s.forecastBetUp = up;
        s.forecastBetStake = stake;
        s.forecastBetIndexSnapshot = s.marketIndex;
        addNews(s, "Forecast bet placed: market will go " + (up ? "UP" : "DOWN") + " ($" + (stake / 1_000_000) + "M staked). Resolves next month.");
        return ActionResult.ok(s);
    }

    private static void tickForecastBet(GameState s) {
        if (!s.forecastBetActive) return;
        boolean wentUp = s.marketIndex > s.forecastBetIndexSnapshot;
        boolean won = (wentUp == s.forecastBetUp) && s.marketIndex != s.forecastBetIndexSnapshot;
        if (s.marketIndex == s.forecastBetIndexSnapshot) {
            // refund on no movement
            s.player().treasury += s.forecastBetStake;
            addNews(s, "Forecast bet: market flat — stake refunded.");
        } else if (won) {
            s.player().treasury += s.forecastBetStake * 2;
            addNews(s, "Forecast bet WON! Market went " + (wentUp ? "UP" : "DOWN") + ". Doubled your stake.");
        } else {
            addNews(s, "Forecast bet LOST. Market went " + (wentUp ? "UP" : "DOWN") + ".");
        }
        s.forecastBetActive = false;
    }

    public static ActionResult stateBanquet(GameState s, String targetId, boolean matched) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBanquetMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastBanquetMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.lastBanquetMonth = s.month;
        int gain = matched ? 12 : 4;
        s.relations.adjust(s.playerCountryId, targetId, gain);
        CountryState t = s.countries.get(targetId);
        addNews(s, "State banquet for " + (t != null ? t.country.name : targetId) + ". +" + gain + " relations"
                + (matched ? " (their favorite menu!)" : "") + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult disasterTriage(GameState s, int saved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTriageMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTriageMonth)) + "mo");
        s.lastTriageMonth = s.month;
        s.player().approval = clamp(s.player().approval + saved, 0, 100);
        s.foodSecurity = clamp(s.foodSecurity + saved, 0, 100);
        addNews(s, "Disaster triage: " + saved + "/5 zones saved. +" + saved + " approval.");
        return ActionResult.ok(s);
    }

    public static ActionResult buildGadget(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastGadgetMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastGadgetMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.lastGadgetMonth = s.month;
        if (correct) {
            s.successfulSpyOps++;
            s.cyberDefenseLevel = Math.min(3, s.cyberDefenseLevel + 1);
            addNews(s, "GADGET BUILT! A working prototype. Cyber defense +1, intel network strengthened.");
        } else {
            addNews(s, "Gadget fizzled — incompatible components. $1M down the drain.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 46: Tax Dial, Whack Corruption, Standoff, Scratch Card, Speechwriter, Prisoner Swap =====

    private static void tickTaxPolicy(GameState s) {
        if (!s.taxPolicySet) return;
        CountryState p = s.player();
        // revenue scales with rate and GDP; approval suffers above ~25%
        p.treasury += (long) s.taxRate * (p.gdp / 2000);
        if (s.taxRate > 30) p.approval = Math.max(0, p.approval - 1);
        else if (s.taxRate < 10) p.approval = clamp(p.approval + 1, 0, 100);
    }

    public static ActionResult setTaxRate(GameState s, int rate) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (rate < 0 || rate > 50) return ActionResult.fail(s, "Rate must be 0-50%");
        s.taxRate = rate;
        s.taxPolicySet = true;
        addNews(s, "Tax rate set to " + rate + "%.");
        return ActionResult.ok(s);
    }

    public static ActionResult whackCorruption(GameState s, int caught) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastWhackMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastWhackMonth)) + "mo");
        s.lastWhackMonth = s.month;
        s.corruption = Math.max(0, s.corruption - caught * 3);
        s.player().approval = clamp(s.player().approval + caught, 0, 100);
        addNews(s, "Anti-corruption sweep: " + caught + " officials caught! Corruption -" + (caught * 3) + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult diplomaticStandoff(GameState s, String targetId, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastStandoffMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastStandoffMonth)) + "mo");
        s.lastStandoffMonth = s.month;
        CountryState t = s.countries.get(targetId);
        if (won) {
            if (t != null) t.military = Math.max(0, t.military - 30);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "STANDOFF: " + (t != null ? t.country.name : targetId) + " backed down! +4 approval, they lost face.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            s.relations.adjust(s.playerCountryId, targetId, -5);
            addNews(s, "STANDOFF: You blinked first. -3 approval, -5 relations.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult scratchCard(GameState s, int matched) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastScratchMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastScratchMonth)) + "mo");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K");
        s.player().treasury -= cost;
        s.lastScratchMonth = s.month;
        if (matched >= 3) {
            s.player().treasury += 4_000_000L;
            addNews(s, "SCRATCH CARD: 3 matches — JACKPOT! +$4M.");
        } else if (matched == 2) {
            s.player().treasury += 1_000_000L;
            addNews(s, "SCRATCH CARD: 2 matches — small win, +$1M.");
        } else {
            addNews(s, "SCRATCH CARD: No match. Better luck next time.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult speechwriter(GameState s, int approvalBonus, int cultureBonus) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSpeechMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSpeechMonth)) + "mo");
        s.lastSpeechMonth = s.month;
        s.player().approval = clamp(s.player().approval + approvalBonus, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + cultureBonus, 0, 100);
        addNews(s, "Speech delivered! +" + approvalBonus + " approval, +" + cultureBonus + " culture.");
        return ActionResult.ok(s);
    }

    public static ActionResult prisonerSwap(GameState s, String targetId, int count) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSwapMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastSwapMonth)) + "mo");
        s.lastSwapMonth = s.month;
        // trade more = better relations but slight approval cost (looks soft)
        s.relations.adjust(s.playerCountryId, targetId, count * 2);
        if (count >= 4) s.player().approval = Math.max(0, s.player().approval - 2);
        else s.player().approval = clamp(s.player().approval + 1, 0, 100);
        CountryState t = s.countries.get(targetId);
        addNews(s, "Prisoner swap with " + (t != null ? t.country.name : targetId) + ": " + count + " exchanged. +" + (count * 2) + " relations.");
        return ActionResult.ok(s);
    }

    // ===== Round 47: Ethical Dilemma, Intel Memory, Press Spin, Tug-of-War, Slots, Pipeline =====

    // choice 0=sacrifice budget, 1=sacrifice liberty, 2=do nothing
    public static ActionResult ethicalDilemma(GameState s, int choice) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastDilemmaMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastDilemmaMonth)) + "mo");
        s.lastDilemmaMonth = s.month;
        CountryState p = s.player();
        switch (choice) {
            case 0: p.treasury -= 4_000_000L; p.approval = clamp(p.approval + 6, 0, 100);
                addNews(s, "DILEMMA: You spent $4M to save lives. The people are grateful (+6 approval)."); break;
            case 1: s.civilLiberties = Math.max(0, s.civilLiberties - 15); p.approval = clamp(p.approval + 3, 0, 100);
                addNews(s, "DILEMMA: You curtailed liberties for security. -15 liberties, +3 approval."); break;
            case 2: p.approval = Math.max(0, p.approval - 8);
                addNews(s, "DILEMMA: You did nothing. The public is appalled. -8 approval."); break;
            default: return ActionResult.fail(s, "Invalid choice");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult intelMemory(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastIntelMemoryMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastIntelMemoryMonth)) + "mo");
        s.lastIntelMemoryMonth = s.month;
        if (correct) {
            s.successfulSpyOps++;
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) {
                    s.intelReports.add(new IntelReport(cs.country.id, s.month,
                            "Memorized briefing: " + cs.country.name + " mil=" + cs.military));
                    break;
                }
            }
            addNews(s, "INTEL MEMORY: Sequence recalled perfectly! Secrets extracted.");
        } else {
            addNews(s, "INTEL MEMORY: Sequence forgotten — the briefing slips away.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult pressSpin(GameState s, boolean goodFraming) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPressSpinMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastPressSpinMonth)) + "mo");
        s.lastPressSpinMonth = s.month;
        if (goodFraming) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "PRESS SPIN: Masterful framing! The story works in your favor. +2 approval.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "PRESS SPIN: Clumsy framing backfired. -4 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult tugOfWar(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTugMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastTugMonth)) + "mo");
        s.lastTugMonth = s.month;
        if (won) {
            s.player().gdp += 1_500_000L;
            s.player().treasury += 2_000_000L;
            addNews(s, "NEGOTIATION WON! Favorable trade deal — +$2M, +$1.5M GDP/mo.");
        } else {
            addNews(s, "NEGOTIATION LOST — the other side held firm. No deal.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult luckySlots(GameState s, int matched) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSlotsMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastSlotsMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M");
        s.player().treasury -= cost;
        s.lastSlotsMonth = s.month;
        if (matched >= 3) { s.player().treasury += 7_000_000L; addNews(s, "SLOTS: 🎰 TRIPLE! Massive payout +$7M!"); }
        else if (matched == 2) { s.player().treasury += 1_500_000L; addNews(s, "SLOTS: Two of a kind, +$1.5M."); }
        else addNews(s, "SLOTS: No luck this spin.");
        return ActionResult.ok(s);
    }

    public static ActionResult pipelineRouter(GameState s, boolean efficient) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPipelineMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastPipelineMonth)) + "mo");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $2M");
        s.player().treasury -= cost;
        s.lastPipelineMonth = s.month;
        if (efficient) {
            s.energyIndex = clamp(s.energyIndex + 12, 0, 100);
            addNews(s, "PIPELINE: Optimal route laid! Energy index +12.");
        } else {
            s.energyIndex = clamp(s.energyIndex + 4, 0, 100);
            s.pollution = clamp(s.pollution + 3, 0, 100);
            addNews(s, "PIPELINE: Inefficient route — energy +4 but pollution +3.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 48: Spy Hunt, Budget Scales, Dice Luck, Slogan, Trivia Duel, Flag Designer =====

    public static ActionResult spyHunt(GameState s, boolean found) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSpyHuntMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSpyHuntMonth)) + "mo");
        s.lastSpyHuntMonth = s.month;
        if (found) {
            s.successfulSpyOps++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.corruption = Math.max(0, s.corruption - 5);
            addNews(s, "SPY HUNT: Enemy agent captured! +4 approval, -5 corruption (network purged).");
        } else {
            addNews(s, "SPY HUNT: The agent slipped away. Better luck next sweep.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult budgetScales(GameState s, boolean balanced) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastScalesMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastScalesMonth)) + "mo");
        s.lastScalesMonth = s.month;
        if (balanced) {
            s.player().treasury += 3_000_000L;
            if (s.creditRating.ordinal() > 0)
                s.creditRating = CreditRating.values()[s.creditRating.ordinal() - 1];
            addNews(s, "BALANCED BUDGET! +$3M efficiency savings, credit rating improved.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "Budget unbalanced — fiscal critics pounce. -2 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult pushLuckDice(GameState s, long winnings) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastDiceMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastDiceMonth)) + "mo");
        s.lastDiceMonth = s.month;
        s.player().treasury += winnings;
        addNews(s, winnings > 0 ? "DICE: Banked $" + (winnings / 1_000_000.0) + "M from the table!"
                : "DICE: Busted — walked away empty-handed.");
        return ActionResult.ok(s);
    }

    public static ActionResult sloganScramble(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSloganMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSloganMonth)) + "mo");
        s.lastSloganMonth = s.month;
        if (correct) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
            addNews(s, "SLOGAN: A catchy campaign line is born! +5 approval, +2 culture.");
        } else {
            addNews(s, "SLOGAN: The messaging fell flat. No effect.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult triviaDuel(GameState s, String rivalId, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTriviaDuelMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastTriviaDuelMonth)) + "mo");
        s.lastTriviaDuelMonth = s.month;
        CountryState r = s.countries.get(rivalId);
        if (won) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.culturalInfluence = clamp(s.culturalInfluence + 4, 0, 100);
            if (rivalId != null) s.relations.adjust(s.playerCountryId, rivalId, 3);
            addNews(s, "TRIVIA DUEL: You bested " + (r != null ? r.country.name : "your rival") + "! +4 approval, +4 culture.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "TRIVIA DUEL: Outwitted by " + (r != null ? r.country.name : "your rival") + ". -2 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult flagDesigner(GameState s, int cultureBonus, int approvalBonus) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.flagDesigned) return ActionResult.fail(s, "National flag already designed (once per game)");
        s.flagDesigned = true;
        s.culturalInfluence = clamp(s.culturalInfluence + cultureBonus, 0, 100);
        s.player().approval = clamp(s.player().approval + approvalBonus, 0, 100);
        addNews(s, "NEW NATIONAL FLAG unveiled! +" + cultureBonus + " culture, +" + approvalBonus + " approval.");
        return ActionResult.ok(s);
    }

    // ===== Round 49: Memory Match, Lock Picking, Hangman, Artillery, Constellation, High-Low =====

    public static ActionResult memoryMatch(GameState s, int flips) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMemoryMatchMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastMemoryMatchMonth)) + "mo");
        s.lastMemoryMatchMonth = s.month;
        // perfect = 6 flips (3 pairs); reward scales inversely with extra flips
        int quality = Math.max(1, 10 - Math.max(0, flips - 6));
        s.educationIndex = clamp(s.educationIndex + quality / 3, 0, 100);
        s.successfulSpyOps++;
        for (CountryState cs : s.countries.values()) {
            if (!cs.country.id.equals(s.playerCountryId)) {
                s.intelReports.add(new IntelReport(cs.country.id, s.month,
                        "Recovered files (" + flips + " flips): " + cs.country.name + " mil=" + cs.military));
                break;
            }
        }
        addNews(s, "MEMORY MATCH: All pairs found in " + flips + " flips! Intel recovered, +" + (quality / 3) + " education.");
        return ActionResult.ok(s);
    }

    public static ActionResult lockPicking(GameState s, boolean opened) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastLockPickMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastLockPickMonth)) + "mo");
        s.lastLockPickMonth = s.month;
        if (opened) {
            s.player().treasury += 4_000_000L;
            addNews(s, "LOCK PICKED! Hidden vault cracked — +$4M recovered assets.");
        } else {
            addNews(s, "LOCK PICKING failed — the tumblers wouldn't align.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult hangmanDecode(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastHangmanMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastHangmanMonth)) + "mo");
        s.lastHangmanMonth = s.month;
        if (solved) {
            s.successfulSpyOps++;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "HANGMAN: Enemy codeword decoded! +3 approval, intel secured.");
        } else {
            addNews(s, "HANGMAN: Codeword uncracked.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult artilleryStrike(GameState s, String targetId, boolean hit) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        War found = null;
        for (War w : s.wars) if (w.opponentId.equals(targetId)) { found = w; break; }
        if (found == null) return ActionResult.fail(s, "Not at war");
        CountryState t = s.countries.get(targetId);
        if (hit) {
            found.playerWarScore = Math.min(100, found.playerWarScore + 15);
            if (t != null) t.military = Math.max(0, t.military - 25);
            addNews(s, "ARTILLERY: Direct hit on " + (t != null ? t.country.name : targetId) + "! War score +15.");
        } else {
            found.playerWarScore = Math.max(-100, found.playerWarScore - 5);
            addNews(s, "ARTILLERY: Shells missed. War score -5.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult constellationConnect(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastConstellationMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastConstellationMonth)) + "mo");
        s.lastConstellationMonth = s.month;
        if (correct) {
            if (s.activeSpaceMission != null) {
                s.activeSpaceMission.finishOnMonth = Math.max(s.month, s.activeSpaceMission.finishOnMonth - 2);
                addNews(s, "CONSTELLATION charted! Active space mission accelerated by 2 months.");
            } else {
                s.educationIndex = clamp(s.educationIndex + 3, 0, 100);
                addNews(s, "CONSTELLATION charted! +3 education (astronomy inspires the nation).");
            }
        } else {
            addNews(s, "CONSTELLATION: Star chart misaligned. No effect.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult highLowCard(GameState s, int streak) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastHighLowMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastHighLowMonth)) + "mo");
        s.lastHighLowMonth = s.month;
        long payout = (long) streak * 1_000_000L;
        s.player().treasury += payout;
        addNews(s, "HIGH-LOW: " + streak + "-card streak! Banked $" + (payout / 1_000_000) + "M.");
        return ActionResult.ok(s);
    }

    // ===== Round 50: Election Map, Heist, Sonar, Escape Room, Vaccine, Tightrope =====

    public static ActionResult electionMap(GameState s, int regionsWon) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastElectionMapMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastElectionMapMonth)) + "mo");
        s.lastElectionMapMonth = s.month;
        s.campaignFundInvested += (long) regionsWon * 1_000_000L;
        s.player().approval = clamp(s.player().approval + regionsWon, 0, 100);
        addNews(s, "CAMPAIGN MAP: Won " + regionsWon + "/5 regions. +" + regionsWon + " approval, campaign momentum.");
        return ActionResult.ok(s);
    }

    public static ActionResult heistPlanner(GameState s, String targetId, boolean success) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastHeistMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastHeistMonth)) + "mo");
        s.lastHeistMonth = s.month;
        CountryState t = s.countries.get(targetId);
        if (success) {
            long loot = Math.min(5_000_000L, t != null ? t.treasury / 4 : 3_000_000L);
            if (t != null) t.treasury -= loot;
            s.player().treasury += loot;
            addNews(s, "HEIST SUCCESS! Extracted $" + (loot / 1_000_000) + "M from " + (t != null ? t.country.name : targetId) + ".");
        } else {
            s.relations.adjust(s.playerCountryId, targetId, -15);
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "HEIST FAILED — operatives exposed! -15 relations, -4 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult submarineHunt(GameState s, String targetId, boolean found) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSonarMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSonarMonth)) + "mo");
        s.lastSonarMonth = s.month;
        CountryState t = s.countries.get(targetId);
        if (found) {
            s.branches.navy += 15;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            if (t != null) t.military = Math.max(0, t.military - 20);
            addNews(s, "SONAR: Enemy submarine sunk! +15 navy, +3 approval.");
        } else {
            addNews(s, "SONAR: The sub escaped into deep water.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult escapeRoom(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastEscapeMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastEscapeMonth)) + "mo");
        s.lastEscapeMonth = s.month;
        if (solved) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            for (CountryState cs : s.countries.values())
                if (!cs.country.id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, cs.country.id, 2);
            addNews(s, "ESCAPE ROOM: Diplomat freed! +5 approval, +2 relations all.");
        } else {
            addNews(s, "ESCAPE ROOM: The riddles stumped your team. Mission incomplete.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult vaccineSequencer(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastVaccineMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastVaccineMonth)) + "mo");
        s.lastVaccineMonth = s.month;
        if (correct) {
            s.healthcareRating = clamp(s.healthcareRating + 10, 0, 100);
            s.pandemicPrepLevel = Math.min(3, s.pandemicPrepLevel + 1);
            addNews(s, "VACCINE developed! +10 healthcare, pandemic prep +1.");
        } else {
            s.player().treasury -= 1_000_000L;
            addNews(s, "VACCINE: Trial sequence flawed. $1M lost to failed research.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult tightropeBalance(GameState s, int score) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTightropeMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTightropeMonth)) + "mo");
        s.lastTightropeMonth = s.month;
        s.player().approval = clamp(s.player().approval + score, 0, 100);
        addNews(s, "TIGHTROPE: Held balance for " + score + " rounds. +" + score + " approval (steady leadership).");
        return ActionResult.ok(s);
    }

    // ===== Round 51: Tic-Tac-Toe, Lights Out, Caesar, Spot Odd, Stacker, Fishing =====

    public static ActionResult ticTacToeDuel(GameState s, String rivalId, int result) {
        // result: 1=win, 0=draw, -1=loss
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTicTacToeMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTicTacToeMonth)) + "mo");
        s.lastTicTacToeMonth = s.month;
        CountryState r = s.countries.get(rivalId);
        if (result > 0) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            if (rivalId != null) s.relations.adjust(s.playerCountryId, rivalId, 3);
            addNews(s, "TIC-TAC-TOE: Beat " + (r != null ? r.country.name : "your rival") + "! +4 approval.");
        } else if (result == 0) {
            addNews(s, "TIC-TAC-TOE: A draw with " + (r != null ? r.country.name : "your rival") + ".");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "TIC-TAC-TOE: Outplayed. -2 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult powerGridRepair(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastLightsOutMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastLightsOutMonth)) + "mo");
        s.lastLightsOutMonth = s.month;
        if (solved) {
            s.energyIndex = clamp(s.energyIndex + 8, 0, 100);
            s.player().gdp += 500_000L;
            addNews(s, "POWER GRID restored! +8 energy index, +$500K GDP/mo.");
        } else {
            addNews(s, "POWER GRID: Couldn't stabilize all nodes. Try again later.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult caesarCipher(GameState s, boolean decoded) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCaesarMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastCaesarMonth)) + "mo");
        s.lastCaesarMonth = s.month;
        if (decoded) {
            s.successfulSpyOps++;
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) {
                    s.intelReports.add(new IntelReport(cs.country.id, s.month, "Decoded cable: " + cs.country.name + " plans revealed."));
                    break;
                }
            }
            addNews(s, "CAESAR CIPHER cracked! Enemy plans intercepted.");
        } else {
            addNews(s, "CAESAR CIPHER: Wrong shift — message stays scrambled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult spotOddOne(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSpotOddMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastSpotOddMonth)) + "mo");
        s.lastSpotOddMonth = s.month;
        if (correct) {
            s.corruption = Math.max(0, s.corruption - 5);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "SABOTEUR SPOTTED! The mole is caught. -5 corruption, +2 approval.");
        } else {
            addNews(s, "SPOT THE SABOTEUR: Wrong target — the mole slips away.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult skyscraperStacker(GameState s, int height) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastStackerMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastStackerMonth)) + "mo");
        s.lastStackerMonth = s.month;
        s.player().gdp += (long) height * 200_000L;
        s.player().approval = clamp(s.player().approval + height / 3, 0, 100);
        addNews(s, "SKYSCRAPER: " + height + " floors built! +$" + (height * 200) + "K GDP/mo.");
        return ActionResult.ok(s);
    }

    public static ActionResult fishingVotes(GameState s, int caught) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastFishingMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastFishingMonth)) + "mo");
        s.lastFishingMonth = s.month;
        s.player().approval = clamp(s.player().approval + caught, 0, 100);
        addNews(s, "FISHING FOR VOTES: Reeled in " + caught + " constituencies! +" + caught + " approval.");
        return ActionResult.ok(s);
    }

    // ===== Round 52: Hanoi, Math Drill, Plinko, Darts, Rhythm, Trade Route =====

    public static ActionResult towerHanoi(GameState s, int moves) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastHanoiMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastHanoiMonth)) + "mo");
        s.lastHanoiMonth = s.month;
        // optimal for 3 disks is 7 moves
        int quality = Math.max(1, 10 - Math.max(0, moves - 7));
        s.player().gdp += (long) quality * 200_000L;
        addNews(s, "SUPPLY CHAIN (Hanoi) solved in " + moves + " moves! +$" + (quality * 200) + "K GDP/mo.");
        return ActionResult.ok(s);
    }

    public static ActionResult mathDrill(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMathMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastMathMonth)) + "mo");
        s.lastMathMonth = s.month;
        if (correct) {
            s.player().treasury += 1_500_000L;
            s.corruption = Math.max(0, s.corruption - 3);
            addNews(s, "BUDGET AUDIT: Correct! Found $1.5M in savings, -3 corruption.");
        } else {
            addNews(s, "BUDGET AUDIT: Miscalculation — no savings found.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult plinko(GameState s, long payout) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPlinkoMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastPlinkoMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M to play");
        s.player().treasury -= cost;
        s.lastPlinkoMonth = s.month;
        s.player().treasury += payout;
        addNews(s, "PLINKO: Chip landed for $" + (payout / 1_000_000.0) + "M (paid $1M to play).");
        return ActionResult.ok(s);
    }

    public static ActionResult darts(GameState s, int score) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastDartsMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastDartsMonth)) + "mo");
        s.lastDartsMonth = s.month;
        s.player().approval = clamp(s.player().approval + score, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + score, 0, 100);
        addNews(s, "DARTS at the gala: scored " + score + "! +" + score + " approval & culture.");
        return ActionResult.ok(s);
    }

    public static ActionResult rhythmDrum(GameState s, boolean perfect) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastRhythmMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastRhythmMonth)) + "mo");
        s.lastRhythmMonth = s.month;
        if (perfect) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.culturalInfluence = clamp(s.culturalInfluence + 4, 0, 100);
            addNews(s, "ANTHEM PERFORMANCE: Flawless rhythm! The crowd roars. +4 approval & culture.");
        } else {
            addNews(s, "ANTHEM PERFORMANCE: Off-beat — a forgettable show.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult tradeRoute(GameState s, boolean optimal) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTradeRouteMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTradeRouteMonth)) + "mo");
        s.lastTradeRouteMonth = s.month;
        if (optimal) {
            s.player().gdp += 1_000_000L;
            s.tradeCaravanIncome += 300_000L;
            addNews(s, "TRADE ROUTE optimized! Shortest path found. +$1M GDP/mo.");
        } else {
            s.player().gdp += 300_000L;
            addNews(s, "TRADE ROUTE: A workable but inefficient path. +$300K GDP/mo.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 53: Connect Four, Anagram, Number Sequence, Emoji Riddle, Maze, True/False =====

    public static ActionResult connectFour(GameState s, String rivalId, int result) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastConnect4Month < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastConnect4Month)) + "mo");
        s.lastConnect4Month = s.month;
        CountryState r = s.countries.get(rivalId);
        if (result > 0) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            if (rivalId != null) s.relations.adjust(s.playerCountryId, rivalId, 3);
            addNews(s, "CONNECT FOUR: Defeated " + (r != null ? r.country.name : "your rival") + "! +4 approval.");
        } else if (result == 0) {
            addNews(s, "CONNECT FOUR: A hard-fought draw.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "CONNECT FOUR: Outmaneuvered. -2 approval.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult anagram(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastAnagramMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastAnagramMonth)) + "mo");
        s.lastAnagramMonth = s.month;
        if (solved) {
            s.successfulSpyOps++;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "ANAGRAM: Codeword unscrambled! Intel + 3 approval.");
        } else {
            addNews(s, "ANAGRAM: The letters didn't form the word.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult numberSequence(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSequenceMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastSequenceMonth)) + "mo");
        s.lastSequenceMonth = s.month;
        if (correct) {
            s.player().treasury += 1_000_000L;
            s.educationIndex = clamp(s.educationIndex + 2, 0, 100);
            addNews(s, "BUDGET PROJECTION: Pattern nailed! +$1M, +2 education.");
        } else {
            addNews(s, "BUDGET PROJECTION: Forecast missed the trend.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult emojiRiddle(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastEmojiMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastEmojiMonth)) + "mo");
        s.lastEmojiMonth = s.month;
        if (correct) {
            s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "EMOJI RIDDLE: Solved! The clever slogan delights the public. +3 culture, +2 approval.");
        } else {
            addNews(s, "EMOJI RIDDLE: Misread the rebus.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult mazeRun(GameState s, boolean reached) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMazeMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastMazeMonth)) + "mo");
        s.lastMazeMonth = s.month;
        if (reached) {
            s.successfulSpyOps++;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "EXTRACTION: Asset reached the safe house! Mission success, +3 approval.");
        } else {
            addNews(s, "EXTRACTION: Wrong turn — the route was compromised.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult trueFalseBlitz(GameState s, int correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTrueFalseMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTrueFalseMonth)) + "mo");
        s.lastTrueFalseMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        s.educationIndex = clamp(s.educationIndex + correct, 0, 100);
        addNews(s, "TRUE/FALSE BLITZ: " + correct + "/4 correct! +" + correct + " approval & education.");
        return ActionResult.ok(s);
    }

    // ===== Round 54: Blackjack, Mastermind, Word Search, Sudoku, Crossword, Prize Wheel =====

    public static ActionResult blackjack(GameState s, boolean won, long bet) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBlackjackMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastBlackjackMonth)) + "mo");
        if (s.player().treasury < bet) return ActionResult.fail(s, "Insufficient stake");
        s.lastBlackjackMonth = s.month;
        if (won) { s.player().treasury += bet; addNews(s, "BLACKJACK: Beat the dealer! +$" + (bet / 1_000_000.0) + "M."); }
        else { s.player().treasury -= bet; addNews(s, "BLACKJACK: House wins. -$" + (bet / 1_000_000.0) + "M."); }
        return ActionResult.ok(s);
    }

    public static ActionResult mastermind(GameState s, boolean cracked) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMastermindMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastMastermindMonth)) + "mo");
        s.lastMastermindMonth = s.month;
        if (cracked) {
            s.successfulSpyOps++;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "MASTERMIND: Secret code cracked! Intel secured, +3 approval.");
        } else addNews(s, "MASTERMIND: Out of guesses — code uncracked.");
        return ActionResult.ok(s);
    }

    public static ActionResult wordSearch(GameState s, boolean found) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastWordSearchMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastWordSearchMonth)) + "mo");
        s.lastWordSearchMonth = s.month;
        if (found) {
            s.successfulSpyOps++;
            s.educationIndex = clamp(s.educationIndex + 2, 0, 100);
            addNews(s, "WORD SEARCH: Hidden keyword found! +2 education, intel noted.");
        } else addNews(s, "WORD SEARCH: Couldn't spot the keyword.");
        return ActionResult.ok(s);
    }

    public static ActionResult sudokuMini(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSudokuMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSudokuMonth)) + "mo");
        s.lastSudokuMonth = s.month;
        if (solved) {
            s.player().treasury += 1_500_000L;
            s.corruption = Math.max(0, s.corruption - 4);
            addNews(s, "AUDIT (Sudoku) solved! Books balanced — +$1.5M, -4 corruption.");
        } else addNews(s, "AUDIT: The numbers didn't reconcile.");
        return ActionResult.ok(s);
    }

    public static ActionResult crossword(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCrosswordMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastCrosswordMonth)) + "mo");
        s.lastCrosswordMonth = s.month;
        if (correct) {
            s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "CROSSWORD: The perfect headline! +3 culture, +2 approval.");
        } else addNews(s, "CROSSWORD: The clue stumped the speechwriters.");
        return ActionResult.ok(s);
    }

    public static ActionResult prizeWheel(GameState s, long payout) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPrizeWheelMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastPrizeWheelMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M to spin");
        s.player().treasury -= cost;
        s.lastPrizeWheelMonth = s.month;
        s.player().treasury += payout;
        addNews(s, "PRIZE WHEEL: Landed $" + (payout / 1_000_000.0) + "M (paid $1M to spin).");
        return ActionResult.ok(s);
    }

    // ===== Round 55: Cup Shuffle, Counterfeit Coin, River Crossing, Kim's Game, 20 Questions, Pancake Sort =====

    public static ActionResult cupShuffle(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCupMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastCupMonth)) + "mo");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K to play");
        s.player().treasury -= cost;
        s.lastCupMonth = s.month;
        if (correct) { s.player().treasury += 2_000_000L; addNews(s, "CUP SHUFFLE: Found the ball! +$2M."); }
        else addNews(s, "CUP SHUFFLE: Wrong cup. Better eyes next time.");
        return ActionResult.ok(s);
    }

    public static ActionResult counterfeitCoin(GameState s, boolean found) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCoinMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastCoinMonth)) + "mo");
        s.lastCoinMonth = s.month;
        if (found) {
            s.corruption = Math.max(0, s.corruption - 6);
            s.player().treasury += 1_000_000L;
            addNews(s, "COUNTERFEIT FOUND! Fraud purged — -6 corruption, +$1M recovered.");
        } else addNews(s, "COUNTERFEIT: Wrong coin flagged — the forger goes free.");
        return ActionResult.ok(s);
    }

    public static ActionResult riverCrossing(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastRiverMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastRiverMonth)) + "mo");
        s.lastRiverMonth = s.month;
        if (solved) {
            s.player().gdp += 800_000L;
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "RIVER CROSSING solved! Delegation delivered. +$800K GDP, +2 approval.");
        } else addNews(s, "RIVER CROSSING failed — something got eaten.");
        return ActionResult.ok(s);
    }

    public static ActionResult kimsGame(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastKimMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastKimMonth)) + "mo");
        s.lastKimMonth = s.month;
        if (correct) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "KIM'S GAME: Sharp eyes! Spotted the missing gift. +3 approval.");
        } else addNews(s, "KIM'S GAME: Memory failed you.");
        return ActionResult.ok(s);
    }

    public static ActionResult twentyQuestions(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTwentyQMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTwentyQMonth)) + "mo");
        s.lastTwentyQMonth = s.month;
        if (correct) {
            s.successfulSpyOps++;
            s.corruption = Math.max(0, s.corruption - 5);
            addNews(s, "MOLE IDENTIFIED through deduction! -5 corruption, network cleaned.");
        } else addNews(s, "20 QUESTIONS: Accused the wrong person — the mole remains.");
        return ActionResult.ok(s);
    }

    public static ActionResult pancakeSort(GameState s, int flips) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPancakeMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastPancakeMonth)) + "mo");
        s.lastPancakeMonth = s.month;
        int quality = Math.max(1, 8 - flips);
        s.player().gdp += (long) quality * 150_000L;
        addNews(s, "PANCAKE SORT: Crates sorted in " + flips + " flips! +$" + (quality * 150) + "K GDP/mo logistics.");
        return ActionResult.ok(s);
    }

    // ===== Round 56: Yahtzee, Snakes & Ladders, Schulte, Word Chain, Make 24, Bingo =====

    public static ActionResult yahtzee(GameState s, int score) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastYahtzeeMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastYahtzeeMonth)) + "mo");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $1M to play");
        s.player().treasury -= cost;
        s.lastYahtzeeMonth = s.month;
        long payout = (long) score * 250_000L;
        s.player().treasury += payout;
        addNews(s, "YAHTZEE: scored " + score + " → $" + (payout / 1_000_000.0) + "M (paid $1M).");
        return ActionResult.ok(s);
    }

    public static ActionResult snakesLadders(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSnakesMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastSnakesMonth)) + "mo");
        s.lastSnakesMonth = s.month;
        if (won) { s.player().approval = clamp(s.player().approval + 3, 0, 100); addNews(s, "SNAKES & LADDERS: Reached the finish! Festival win, +3 approval."); }
        else addNews(s, "SNAKES & LADDERS: Didn't finish in time.");
        return ActionResult.ok(s);
    }

    public static ActionResult schulteTable(GameState s, boolean perfect) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSchulteMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastSchulteMonth)) + "mo");
        s.lastSchulteMonth = s.month;
        if (perfect) {
            s.educationIndex = clamp(s.educationIndex + 3, 0, 100);
            s.successfulSpyOps++;
            addNews(s, "FOCUS DRILL: Flawless concentration! +3 education, sharper agents.");
        } else addNews(s, "FOCUS DRILL: Lost focus — tapped out of order.");
        return ActionResult.ok(s);
    }

    public static ActionResult wordChain(GameState s, int length) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastWordChainMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastWordChainMonth)) + "mo");
        s.lastWordChainMonth = s.month;
        s.culturalInfluence = clamp(s.culturalInfluence + length, 0, 100);
        for (CountryState cs : s.countries.values())
            if (!cs.country.id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, cs.country.id, length >= 4 ? 1 : 0);
        addNews(s, "WORD CHAIN: Built a " + length + "-word chain at the summit! +" + length + " culture.");
        return ActionResult.ok(s);
    }

    public static ActionResult make24(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMake24Month < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastMake24Month)) + "mo");
        s.lastMake24Month = s.month;
        if (correct) {
            s.player().treasury += 1_200_000L;
            s.educationIndex = clamp(s.educationIndex + 2, 0, 100);
            addNews(s, "MAKE 24: Solved the budget brain-teaser! +$1.2M, +2 education.");
        } else addNews(s, "MAKE 24: The numbers didn't add up.");
        return ActionResult.ok(s);
    }

    public static ActionResult bingo(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBingoMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastBingoMonth)) + "mo");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K to play");
        s.player().treasury -= cost;
        s.lastBingoMonth = s.month;
        if (won) { s.player().treasury += 3_000_000L; addNews(s, "BINGO! A complete line — +$3M (paid $500K)."); }
        else addNews(s, "BINGO: No line this round.");
        return ActionResult.ok(s);
    }

    // ===== Round 57: Minesweeper, Sliding Puzzle, Liar's Dice, Roulette, Guess GDP, Name Nation =====

    public static ActionResult minesweeper(GameState s, boolean cleared) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMineMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastMineMonth)) + "mo");
        s.lastMineMonth = s.month;
        if (cleared) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "MINEFIELD CLEARED! Engineers safe. +4 approval.");
        } else { s.player().treasury -= 1_000_000L; addNews(s, "MINE TRIGGERED! -$1M damages."); }
        return ActionResult.ok(s);
    }

    public static ActionResult slidingPuzzle(GameState s, int moves) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSlidingMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSlidingMonth)) + "mo");
        s.lastSlidingMonth = s.month;
        int quality = Math.max(1, 8 - moves);
        s.player().gdp += (long) quality * 150_000L;
        addNews(s, "INFRASTRUCTURE arranged in " + moves + " moves! +$" + (quality * 150) + "K GDP/mo.");
        return ActionResult.ok(s);
    }

    public static ActionResult liarsDice(GameState s, boolean won, long bet) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastLiarsDiceMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastLiarsDiceMonth)) + "mo");
        if (s.player().treasury < bet) return ActionResult.fail(s, "Insufficient stake");
        s.lastLiarsDiceMonth = s.month;
        if (won) { s.player().treasury += bet; addNews(s, "LIAR'S DICE: Called the bluff right! +$" + (bet / 1_000_000.0) + "M."); }
        else { s.player().treasury -= bet; addNews(s, "LIAR'S DICE: Outbluffed. -$" + (bet / 1_000_000.0) + "M."); }
        return ActionResult.ok(s);
    }

    public static ActionResult rouletteTable(GameState s, boolean won, long bet, int multiplier) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastRouletteTableMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastRouletteTableMonth)) + "mo");
        if (s.player().treasury < bet) return ActionResult.fail(s, "Insufficient stake");
        s.lastRouletteTableMonth = s.month;
        if (won) { long win = bet * multiplier; s.player().treasury += win; addNews(s, "ROULETTE: Hit! +$" + (win / 1_000_000.0) + "M (×" + multiplier + ")."); }
        else { s.player().treasury -= bet; addNews(s, "ROULETTE: Lost $" + (bet / 1_000_000.0) + "M."); }
        return ActionResult.ok(s);
    }

    public static ActionResult guessGdp(GameState s, boolean close) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastGuessGdpMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastGuessGdpMonth)) + "mo");
        s.lastGuessGdpMonth = s.month;
        if (close) {
            s.player().treasury += 1_000_000L;
            s.educationIndex = clamp(s.educationIndex + 2, 0, 100);
            addNews(s, "ECONOMIC FORECAST spot-on! +$1M, +2 education.");
        } else addNews(s, "ECONOMIC FORECAST way off the mark.");
        return ActionResult.ok(s);
    }

    public static ActionResult nameThatNation(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastNameNationMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastNameNationMonth)) + "mo");
        s.lastNameNationMonth = s.month;
        if (correct) {
            s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
            addNews(s, "GEOGRAPHY QUIZ: Correct! Diplomatic savvy on display. +3 culture.");
        } else addNews(s, "GEOGRAPHY QUIZ: Wrong nation — embarrassing mix-up.");
        return ActionResult.ok(s);
    }

    // ===== Round 58: Morse, Color Mix, Nonogram, Checkers, Telephone, Coin Parlay =====

    public static ActionResult morseCode(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMorseMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastMorseMonth)) + "mo");
        s.lastMorseMonth = s.month;
        if (correct) { s.successfulSpyOps++; s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "MORSE: Signal confirmed! Intercept logged, +2 approval."); }
        else addNews(s, "MORSE: Signal garbled — message lost.");
        return ActionResult.ok(s);
    }

    public static ActionResult colorMixing(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastColorMixMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastColorMixMonth)) + "mo");
        s.lastColorMixMonth = s.month;
        if (correct) { s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100);
            addNews(s, "MURAL: Perfect color! The national artwork dazzles. +3 culture."); }
        else addNews(s, "MURAL: Wrong shade — the painters grumble.");
        return ActionResult.ok(s);
    }

    public static ActionResult nonogram(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastNonogramMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastNonogramMonth)) + "mo");
        s.lastNonogramMonth = s.month;
        if (solved) { s.player().treasury += 1_200_000L; s.corruption = Math.max(0, s.corruption - 3);
            addNews(s, "LEDGER AUDIT solved! +$1.2M reconciled, -3 corruption."); }
        else addNews(s, "LEDGER AUDIT: The figures didn't line up.");
        return ActionResult.ok(s);
    }

    public static ActionResult checkersJump(GameState s, boolean cleared) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCheckersMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastCheckersMonth)) + "mo");
        s.lastCheckersMonth = s.month;
        if (cleared) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            for (War w : s.wars) w.playerWarScore = Math.min(100, w.playerWarScore + 5);
            addNews(s, "TACTICS BOARD: Perfect capture chain! +3 approval, war score up.");
        } else addNews(s, "TACTICS BOARD: A clumsy maneuver — pieces stranded.");
        return ActionResult.ok(s);
    }

    public static ActionResult telephoneWhisper(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTelephoneMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastTelephoneMonth)) + "mo");
        s.lastTelephoneMonth = s.month;
        if (correct) {
            for (CountryState cs : s.countries.values())
                if (!cs.country.id.equals(s.playerCountryId)) s.relations.adjust(s.playerCountryId, cs.country.id, 2);
            addNews(s, "DIPLOMATIC CABLE relayed accurately! +2 relations all.");
        } else { s.relations.adjust(s.playerCountryId, s.playerCountryId, 0); addNews(s, "DIPLOMATIC CABLE garbled — a minor misunderstanding."); }
        return ActionResult.ok(s);
    }

    public static ActionResult coinParlay(GameState s, int streak) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastParlayMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastParlayMonth)) + "mo");
        s.lastParlayMonth = s.month;
        long payout = (long) streak * 1_000_000L;
        s.player().treasury += payout;
        addNews(s, "COIN PARLAY: " + streak + "-flip streak! Banked $" + (payout / 1_000_000) + "M.");
        return ActionResult.ok(s);
    }

    // ===== Round 59: Knapsack, Dominoes, Threat Rank, Knight Move, Odds & Evens, Categories =====

    public static ActionResult knapsack(GameState s, boolean optimal) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastKnapsackMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastKnapsackMonth)) + "mo");
        s.lastKnapsackMonth = s.month;
        if (optimal) { s.player().approval = clamp(s.player().approval + 4, 0, 100); s.foodSecurity = clamp(s.foodSecurity + 3, 0, 100);
            addNews(s, "RELIEF PACKING: Optimal load! Maximum aid delivered. +4 approval, +3 food security."); }
        else { s.player().approval = clamp(s.player().approval + 1, 0, 100); addNews(s, "RELIEF PACKING: Suboptimal load — some capacity wasted. +1 approval."); }
        return ActionResult.ok(s);
    }

    public static ActionResult dominoes(GameState s, boolean chained) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastDominoesMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastDominoesMonth)) + "mo");
        s.lastDominoesMonth = s.month;
        if (chained) { s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100); addNews(s, "DOMINOES: Full chain built at the festival! +3 culture."); }
        else addNews(s, "DOMINOES: The chain broke — mismatched ends.");
        return ActionResult.ok(s);
    }

    public static ActionResult threatRank(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastThreatRankMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastThreatRankMonth)) + "mo");
        s.lastThreatRankMonth = s.month;
        if (correct) { s.successfulSpyOps++; s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "THREAT ASSESSMENT: Priorities correct! Resources well allocated. +3 approval."); }
        else addNews(s, "THREAT ASSESSMENT: Misjudged the priorities.");
        return ActionResult.ok(s);
    }

    public static ActionResult knightMove(GameState s, boolean captured) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastKnightMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastKnightMonth)) + "mo");
        s.lastKnightMonth = s.month;
        if (captured) {
            for (War w : s.wars) w.playerWarScore = Math.min(100, w.playerWarScore + 8);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "TACTICAL STRIKE: Enemy commander captured! War score up, +2 approval.");
        } else addNews(s, "TACTICAL STRIKE: The maneuver missed.");
        return ActionResult.ok(s);
    }

    public static ActionResult oddsEvens(GameState s, boolean won, long bet) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastOddsEvensMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastOddsEvensMonth)) + "mo");
        if (s.player().treasury < bet) return ActionResult.fail(s, "Insufficient stake");
        s.lastOddsEvensMonth = s.month;
        if (won) { s.player().treasury += bet; addNews(s, "ODDS & EVENS: Called it right! +$" + (bet / 1_000_000.0) + "M."); }
        else { s.player().treasury -= bet; addNews(s, "ODDS & EVENS: Wrong call. -$" + (bet / 1_000_000.0) + "M."); }
        return ActionResult.ok(s);
    }

    public static ActionResult categoriesQuiz(GameState s, int correct, int total) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCategoriesMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastCategoriesMonth)) + "mo");
        s.lastCategoriesMonth = s.month;
        if (correct == total) { s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100); s.educationIndex = clamp(s.educationIndex + 2, 0, 100);
            addNews(s, "CATEGORIES: Perfect selection! +3 culture, +2 education."); }
        else addNews(s, "CATEGORIES: " + correct + "/" + total + " — some choices were off.");
        return ActionResult.ok(s);
    }

    // ===== Round 60: Wordle, Match Capitals, Forgery, ATC, Typo Hunt, Merge Tiles =====

    public static ActionResult wordleGame(GameState s, boolean solved, int guesses) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastWordleMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastWordleMonth)) + "mo");
        s.lastWordleMonth = s.month;
        if (solved) {
            s.successfulSpyOps++;
            int bonus = Math.max(2, 7 - guesses);
            s.player().approval = clamp(s.player().approval + bonus, 0, 100);
            addNews(s, "ACCESS CODE cracked in " + guesses + " tries! +" + bonus + " approval, system breached.");
        } else addNews(s, "ACCESS CODE: Locked out — code uncracked.");
        return ActionResult.ok(s);
    }

    public static ActionResult matchCapitals(GameState s, int correct, int total) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastCapitalsMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastCapitalsMonth)) + "mo");
        s.lastCapitalsMonth = s.month;
        s.culturalInfluence = clamp(s.culturalInfluence + correct, 0, 100);
        addNews(s, "GEOGRAPHY: Matched " + correct + "/" + total + " capitals! +" + correct + " culture.");
        return ActionResult.ok(s);
    }

    public static ActionResult spotForgery(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastForgeryMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastForgeryMonth)) + "mo");
        s.lastForgeryMonth = s.month;
        if (correct) { s.corruption = Math.max(0, s.corruption - 5); s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "FORGERY DETECTED! Fraud stopped. -5 corruption, +2 approval."); }
        else addNews(s, "FORGERY: Missed the fake — the forger profits.");
        return ActionResult.ok(s);
    }

    public static ActionResult airTrafficControl(GameState s, boolean safe) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastAtcMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastAtcMonth)) + "mo");
        s.lastAtcMonth = s.month;
        if (safe) { s.player().gdp += 500_000L; s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "AIR TRAFFIC: All flights landed safely! +$500K, +2 approval."); }
        else { s.player().approval = Math.max(0, s.player().approval - 4); addNews(s, "AIR TRAFFIC: Near miss! Public alarm. -4 approval."); }
        return ActionResult.ok(s);
    }

    public static ActionResult typoHunt(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTypoMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastTypoMonth)) + "mo");
        s.lastTypoMonth = s.month;
        if (correct) { s.player().approval = clamp(s.player().approval + 2, 0, 100); s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
            addNews(s, "PROOFREAD: Typo caught before the speech! +2 approval."); }
        else { s.player().approval = Math.max(0, s.player().approval - 2); addNews(s, "PROOFREAD: A typo slipped into the broadcast — mild embarrassment."); }
        return ActionResult.ok(s);
    }

    public static ActionResult mergeTiles(GameState s, int maxTile) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMergeMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastMergeMonth)) + "mo");
        s.lastMergeMonth = s.month;
        long payout = (long) maxTile * 100_000L;
        s.player().treasury += payout;
        addNews(s, "MERGE: Reached tile " + maxTile + "! +$" + (payout / 1_000_000.0) + "M.");
        return ActionResult.ok(s);
    }

    // ===== Round 61: Nim, RPSLS, Arm Wrestle, Magic 8-Ball, Name Year, Reflex Tap =====

    public static ActionResult nim(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastNimMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastNimMonth)) + "mo");
        s.lastNimMonth = s.month;
        if (won) { s.player().approval = clamp(s.player().approval + 3, 0, 100); addNews(s, "NIM: Outwitted the AI! +3 approval."); }
        else addNews(s, "NIM: The AI forced your hand.");
        return ActionResult.ok(s);
    }

    public static ActionResult rpsls(GameState s, String rivalId, int result) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastRpslsMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastRpslsMonth)) + "mo");
        s.lastRpslsMonth = s.month;
        CountryState r = s.countries.get(rivalId);
        if (result > 0) { s.player().approval = clamp(s.player().approval + 2, 0, 100); if (rivalId != null) s.relations.adjust(s.playerCountryId, rivalId, 2);
            addNews(s, "RPSLS: Beat " + (r != null ? r.country.name : "rival") + "! +2 approval."); }
        else if (result == 0) addNews(s, "RPSLS: A tie.");
        else addNews(s, "RPSLS: Lost the round.");
        return ActionResult.ok(s);
    }

    public static ActionResult armWrestle(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastArmWrestleMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastArmWrestleMonth)) + "mo");
        s.lastArmWrestleMonth = s.month;
        if (won) { s.player().approval = clamp(s.player().approval + 3, 0, 100); addNews(s, "ARM WRESTLE: Pinned the strongman! Strength on display, +3 approval."); }
        else addNews(s, "ARM WRESTLE: Edged out at the gala.");
        return ActionResult.ok(s);
    }

    public static ActionResult magic8(GameState s, int swing) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMagic8Month < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastMagic8Month)) + "mo");
        s.lastMagic8Month = s.month;
        s.player().approval = clamp(s.player().approval + swing, 0, 100);
        addNews(s, "MAGIC 8-BALL consulted. Morale " + (swing >= 0 ? "+" : "") + swing + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult nameYear(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastNameYearMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastNameYearMonth)) + "mo");
        s.lastNameYearMonth = s.month;
        if (correct) { s.educationIndex = clamp(s.educationIndex + 2, 0, 100); s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
            addNews(s, "HISTORY QUIZ: Correct year! +2 education, +1 culture."); }
        else addNews(s, "HISTORY QUIZ: Wrong year.");
        return ActionResult.ok(s);
    }

    public static ActionResult reflexTap(GameState s, boolean caught) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastReflexMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastReflexMonth)) + "mo");
        s.lastReflexMonth = s.month;
        if (caught) { s.successfulSpyOps++; s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "REFLEX: Courier intercepted! +2 approval, intel seized."); }
        else addNews(s, "REFLEX: Too slow — the courier escaped.");
        return ActionResult.ok(s);
    }

    // ===== Round 62: Reversi, Battleship, Peg Solitaire, Dots & Boxes, Sokoban, Mahjong =====

    public static ActionResult reversi(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastReversiMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastReversiMonth)) + "mo");
        s.lastReversiMonth = s.month;
        if (won) { s.player().approval = clamp(s.player().approval + 3, 0, 100); addNews(s, "REVERSI: Flipped the board your way! +3 approval."); }
        else addNews(s, "REVERSI: Outflanked by the rival.");
        return ActionResult.ok(s);
    }

    public static ActionResult battleship(GameState s, boolean sunk) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBattleshipMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastBattleshipMonth)) + "mo");
        s.lastBattleshipMonth = s.month;
        if (sunk) { s.branches.navy += 15; s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "BATTLESHIP: Enemy vessel sunk! +15 navy, +3 approval."); }
        else addNews(s, "BATTLESHIP: Ran out of salvos — ship escaped.");
        return ActionResult.ok(s);
    }

    public static ActionResult pegSolitaire(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPegMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastPegMonth)) + "mo");
        s.lastPegMonth = s.month;
        if (solved) { s.educationIndex = clamp(s.educationIndex + 3, 0, 100); addNews(s, "PEG SOLITAIRE: Down to one peg — masterful! +3 education."); }
        else addNews(s, "PEG SOLITAIRE: Stuck with pegs stranded.");
        return ActionResult.ok(s);
    }

    public static ActionResult dotsBoxes(GameState s, boolean won) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastDotsBoxesMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastDotsBoxesMonth)) + "mo");
        s.lastDotsBoxesMonth = s.month;
        if (won) { s.player().approval = clamp(s.player().approval + 2, 0, 100); s.culturalInfluence = clamp(s.culturalInfluence + 2, 0, 100);
            addNews(s, "DOTS & BOXES: Claimed the most squares! +2 approval & culture."); }
        else addNews(s, "DOTS & BOXES: The rival boxed you out.");
        return ActionResult.ok(s);
    }

    public static ActionResult sokoban(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSokobanMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastSokobanMonth)) + "mo");
        s.lastSokobanMonth = s.month;
        if (solved) { s.player().gdp += 500_000L; addNews(s, "WAREHOUSE: Crate delivered to its slot! +$500K/mo logistics."); }
        else addNews(s, "WAREHOUSE: Crate jammed in a corner.");
        return ActionResult.ok(s);
    }

    public static ActionResult mahjong(GameState s, boolean cleared) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastMahjongMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastMahjongMonth)) + "mo");
        s.lastMahjongMonth = s.month;
        if (cleared) { s.culturalInfluence = clamp(s.culturalInfluence + 3, 0, 100); addNews(s, "MAHJONG: Layout cleared! +3 culture."); }
        else addNews(s, "MAHJONG: No moves left — tiles remain.");
        return ActionResult.ok(s);
    }

    // ===== Round 63: Penalty, Logic Grid, Claw, Balloon, Spelling Bee, Archery =====

    public static ActionResult penaltyShootout(GameState s, boolean scored) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPenaltyMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastPenaltyMonth)) + "mo");
        s.lastPenaltyMonth = s.month;
        if (scored) { s.player().approval = clamp(s.player().approval + 3, 0, 100); addNews(s, "PENALTY: GOAL! The crowd erupts. +3 approval."); }
        else addNews(s, "PENALTY: Saved by the keeper. The stadium groans.");
        return ActionResult.ok(s);
    }

    public static ActionResult logicGrid(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastLogicGridMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastLogicGridMonth)) + "mo");
        s.lastLogicGridMonth = s.month;
        if (correct) { s.successfulSpyOps++; s.corruption = Math.max(0, s.corruption - 5); s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "LOGIC GRID: Double agent unmasked! -5 corruption, +3 approval."); }
        else addNews(s, "LOGIC GRID: Faulty deduction — the agent stays hidden.");
        return ActionResult.ok(s);
    }

    public static ActionResult clawMachine(GameState s, boolean grabbed) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastClawMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastClawMonth)) + "mo");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $500K to play");
        s.player().treasury -= cost;
        s.lastClawMonth = s.month;
        if (grabbed) { s.player().treasury += 2_500_000L; addNews(s, "CLAW: Grabbed the prize! +$2.5M."); }
        else addNews(s, "CLAW: It slipped out at the last second.");
        return ActionResult.ok(s);
    }

    public static ActionResult hotAirBalloon(GameState s, boolean onTarget) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBalloonMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastBalloonMonth)) + "mo");
        s.lastBalloonMonth = s.month;
        if (onTarget) { s.player().approval = clamp(s.player().approval + 2, 0, 100); s.player().gdp += 300_000L; s.monthlyTourismRevenue += 200_000;
            addNews(s, "BALLOON FESTIVAL: Perfect altitude! Tourists flock. +2 approval, tourism up."); }
        else addNews(s, "BALLOON FESTIVAL: Over/undershot the target height.");
        return ActionResult.ok(s);
    }

    public static ActionResult spellingBee(GameState s, boolean correct) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastSpellingMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastSpellingMonth)) + "mo");
        s.lastSpellingMonth = s.month;
        if (correct) { s.educationIndex = clamp(s.educationIndex + 3, 0, 100); s.culturalInfluence = clamp(s.culturalInfluence + 1, 0, 100);
            addNews(s, "SPELLING BEE: Correct! National pride at the summit. +3 education."); }
        else addNews(s, "SPELLING BEE: Misspelled — a diplomatic blush.");
        return ActionResult.ok(s);
    }

    public static ActionResult archeryContest(GameState s, int score) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastArcheryMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastArcheryMonth)) + "mo");
        s.lastArcheryMonth = s.month;
        s.player().approval = clamp(s.player().approval + score, 0, 100);
        if (score >= 5) s.branches.army += 5;
        addNews(s, "ARCHERY: scored " + score + "! +" + score + " approval" + (score >= 5 ? ", troops inspired." : "."));
        return ActionResult.ok(s);
    }

    // ===== Round 64: Frogger, Tower Defense, Fruit Slice, Jigsaw, Plate Spinning, Bowling =====

    public static ActionResult froggerCross(GameState s, boolean crossed) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastFroggerMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastFroggerMonth)) + "mo");
        s.lastFroggerMonth = s.month;
        if (crossed) { s.player().gdp += 500_000L; s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "CONVOY: Aid convoy crossed safely! +$500K, +2 approval."); }
        else addNews(s, "CONVOY: Ambushed on the road — supplies lost.");
        return ActionResult.ok(s);
    }

    public static ActionResult towerDefense(GameState s, boolean held) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastTowerDefMonth < 4) return ActionResult.fail(s, "Cooldown: " + (4 - (s.month - s.lastTowerDefMonth)) + "mo");
        s.lastTowerDefMonth = s.month;
        if (held) { s.player().approval = clamp(s.player().approval + 3, 0, 100); for (War w : s.wars) w.playerWarScore = Math.min(100, w.playerWarScore + 5);
            addNews(s, "TOWER DEFENSE: The breach held! +3 approval, enemy repelled."); }
        else { s.player().approval = Math.max(0, s.player().approval - 3); addNews(s, "TOWER DEFENSE: Defenses overrun. -3 approval."); }
        return ActionResult.ok(s);
    }

    public static ActionResult fruitSlice(GameState s, int combo) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastFruitMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastFruitMonth)) + "mo");
        s.lastFruitMonth = s.month;
        s.player().approval = clamp(s.player().approval + combo, 0, 100);
        s.culturalInfluence = clamp(s.culturalInfluence + combo, 0, 100);
        addNews(s, "FRUIT FESTIVAL: " + combo + "-combo slice show! +" + combo + " approval & culture.");
        return ActionResult.ok(s);
    }

    public static ActionResult jigsaw(GameState s, boolean solved) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastJigsawMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastJigsawMonth)) + "mo");
        s.lastJigsawMonth = s.month;
        if (solved) { s.player().gdp += 600_000L; s.educationIndex = clamp(s.educationIndex + 2, 0, 100);
            addNews(s, "BLUEPRINT (jigsaw) assembled! +$600K infrastructure, +2 education."); }
        else addNews(s, "BLUEPRINT: Pieces don't fit — back to the drawing board.");
        return ActionResult.ok(s);
    }

    public static ActionResult plateSpinning(GameState s, int kept) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastPlatesMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastPlatesMonth)) + "mo");
        s.lastPlatesMonth = s.month;
        s.player().approval = clamp(s.player().approval + kept, 0, 100);
        addNews(s, "MULTITASKING: Kept " + kept + " plates spinning! +" + kept + " approval (great administration).");
        return ActionResult.ok(s);
    }

    public static ActionResult bowling(GameState s, int pins) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.month - s.lastBowlingMonth < 3) return ActionResult.fail(s, "Cooldown: " + (3 - (s.month - s.lastBowlingMonth)) + "mo");
        s.lastBowlingMonth = s.month;
        long payout = (long) pins * 200_000L;
        s.player().treasury += payout;
        s.player().approval = clamp(s.player().approval + (pins == 10 ? 2 : 0), 0, 100);
        addNews(s, "BOWLING: knocked down " + pins + " pins!" + (pins == 10 ? " STRIKE! +2 approval." : "") + " +$" + (payout / 1_000_000.0) + "M.");
        return ActionResult.ok(s);
    }

    // ===== Round 65: Happiness, Demographics, Transport, Lobbying, SPR, Report Card =====

    private static void tickHappiness(GameState s) {
        int h = (s.player().approval + s.healthcareRating + s.civilLiberties + s.foodSecurity) / 4;
        s.happinessIndex = clamp(h, 0, 100);
        if (s.happinessIndex > 75) {
            s.player().gdp += 500_000L;
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
        } else if (s.happinessIndex < 25) {
            s.player().approval = Math.max(0, s.player().approval - 1);
        }
    }

    private static void tickDemographics(GameState s) {
        int overall = s.player().approval;
        // each bloc drifts slowly toward overall, with a characteristic bias
        s.demoYouth = clamp(s.demoYouth + Integer.signum(overall + s.civilLiberties / 10 - s.demoYouth), 0, 100);
        s.demoElderly = clamp(s.demoElderly + Integer.signum(overall + (s.pensionFundActive ? 5 : -2) - s.demoElderly), 0, 100);
        s.demoUrban = clamp(s.demoUrban + Integer.signum(overall + s.culturalInfluence / 10 - s.demoUrban), 0, 100);
        s.demoRural = clamp(s.demoRural + Integer.signum(overall + (s.agriSubsidyActive ? 5 : 0) - s.demoRural), 0, 100);
    }

    private static void tickTransport(GameState s) {
        if (s.transportLevel <= 0) return;
        s.player().gdp += (long) s.transportLevel * 300_000L;
        s.tradeCaravanIncome += (long) s.transportLevel * 50_000L;
    }

    public static ActionResult upgradeTransport2(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.transportLevel >= 3) return ActionResult.fail(s, "Network at max level");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $5M");
        s.player().treasury -= cost;
        s.transportLevel++;
        addNews(s, "Transport network upgraded to Level " + s.transportLevel + ". +GDP, +caravan income.");
        return ActionResult.ok(s);
    }

    public static ActionResult buildStrategicReserve(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.strategicReserveBuilt) return ActionResult.fail(s, "Reserve already built");
        long cost = 6_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $6M");
        s.player().treasury -= cost;
        s.strategicReserveBuilt = true;
        s.reserveBarrels = 40;
        addNews(s, "Strategic Petroleum Reserve established. Auto-cushions energy crises.");
        return ActionResult.ok(s);
    }

    private static void maybeLobbyingOffer(GameState s, Random rng) {
        if (s.month - s.lastLobbyMonth < 12) return;
        if (rng.nextInt(100) >= 6) return;
        s.lastLobbyMonth = s.month;
        GameEvent ev = new GameEvent();
        ev.id = "lobby-" + s.month;
        ev.kind = EventKind.SCANDAL;
        ev.month = s.month;
        ev.title = "Special Interest Offer";
        ev.body = "A powerful lobby offers a generous 'donation' in exchange for favorable policy.";
        ev.choices.add(new EventChoice("Accept the donation (+$5M)").treasury(5_000_000).approval(-3));
        ev.choices.add(new EventChoice("Politely decline").approval(2));
        ev.choices.add(new EventChoice("Expose them publicly").approval(4).relAll(-1));
        s.pendingEvents.add(ev);
        // accepting raises corruption — handled via a tag on resolve
    }

    // ===== Round 66: Unemployment, Rule of Law, Immigration, Carbon Credits, Public Wages, Housing =====

    private static void tickUnemployment(GameState s) {
        CountryState p = s.player();
        int u = 20 - (int)(p.gdp / 5_000_000L) - s.educationIndex / 10;
        if (s.fdiPolicyActive) u -= 3;
        if (s.aiLabBuilt) u += 4;          // automation displaces workers
        if (s.immigrationPolicy == ImmigrationPolicy.OPEN) u += 2;
        if (s.immigrationPolicy == ImmigrationPolicy.CLOSED) u -= 1;
        s.unemploymentRate = clamp(u, 2, 50);
        if (s.unemploymentRate > 18) {
            p.approval = Math.max(0, p.approval - 1);
            s.demoYouth = clamp(s.demoYouth - 1, 0, 100);
        }
    }

    private static void tickRuleOfLaw(GameState s) {
        int target = 60 - s.corruption / 2 + s.civilLiberties / 4 - (s.surveillanceActive ? 10 : 0) + (s.nationalIdBuilt ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.ruleOfLaw < target) s.ruleOfLaw++;
        else if (s.ruleOfLaw > target) s.ruleOfLaw--;
        if (s.ruleOfLaw > 70) {
            s.player().gdp += 400_000L;     // investor confidence
        } else if (s.ruleOfLaw < 30) {
            s.corruption = clamp(s.corruption + 1, 0, 100);
        }
    }

    private static void tickImmigration(GameState s) {
        switch (s.immigrationPolicy) {
            case OPEN:
                s.playerPopulation += s.playerPopulation / 600;
                s.factions.workers -= 1; s.factions.business += 1;
                break;
            case CLOSED:
                s.factions.workers += 1;
                break;
            default: break;
        }
    }

    public static ActionResult setImmigrationPolicy(GameState s, ImmigrationPolicy policy) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.immigrationPolicy == policy) return ActionResult.fail(s, "Already set");
        s.immigrationPolicy = policy;
        addNews(s, "Immigration policy set to " + policy.label + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult sellCarbonCredits(GameState s) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (s.pollution >= 30) return ActionResult.fail(s, "Pollution must be under 30 to have surplus credits");
        if (!s.climateAccordSigned) return ActionResult.fail(s, "Must be in the Climate Accord to trade credits");
        if (s.month - s.lastCarbonSaleMonth < 6) return ActionResult.fail(s, "Cooldown: " + (6 - (s.month - s.lastCarbonSaleMonth)) + "mo");
        s.lastCarbonSaleMonth = s.month;
        long income = (30 - s.pollution) * 200_000L;
        s.player().treasury += income;
        addNews(s, "Sold carbon credits for $" + (income / 1_000_000.0) + "M (low-pollution surplus).");
        return ActionResult.ok(s);
    }

    private static void tickPublicWages(GameState s, Random rng) {
        CountryState p = s.player();
        switch (s.publicWageLevel) {
            case 3:
                p.treasury -= 1_500_000L;
                s.factions.workers += 1;
                break;
            case 1:
                p.treasury += 500_000L;
                if (rng.nextInt(100) < 10 && s.activeRebellion == null) {
                    p.approval = Math.max(0, p.approval - 2);
                    if (s.month % 6 == 0) addNews(s, "Public sector strike over low wages! -2 approval.");
                }
                s.factions.workers -= 1;
                break;
            default: break;
        }
    }

    public static ActionResult setPublicWages(GameState s, int level) {
        if (s.gameOver) return ActionResult.fail(s, "Game over");
        if (level < 1 || level > 3) return ActionResult.fail(s, "Invalid level");
        s.publicWageLevel = level;
        addNews(s, "Public sector wages set to " + (level == 1 ? "Low" : level == 2 ? "Standard" : "High") + ".");
        return ActionResult.ok(s);
    }

    private static void tickHousing(GameState s) {
        int target = 40 + s.publicHousingLevel * 8 + s.transportLevel * 3 - (s.unemploymentRate > 15 ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.housingIndex < target) s.housingIndex++;
        else if (s.housingIndex > target) s.housingIndex--;
        if (s.housingIndex < 30) s.demoUrban = clamp(s.demoUrban - 1, 0, 100);
        else if (s.housingIndex > 70) s.demoUrban = clamp(s.demoUrban + 1, 0, 100);
    }


    private static void tickStockMarket(GameState s, Random rng) {
        int drift = (int) (s.player().gdp / 200_000_000L) + (s.player().approval - 50) / 10 - (s.ruleOfLaw < 40 ? 3 : 0);
        int noise = rng.nextInt(7) - 3;
        int delta = drift + noise;
        s.stockIndex = clamp(s.stockIndex + delta, 100, 100000);
        if (s.stockHoldings > 0) {
            // holdings track the index proportionally
            s.stockHoldings = s.stockHoldings + (s.stockHoldings * delta) / Math.max(1, s.stockIndex - delta);
            if (s.stockHoldings < 0) s.stockHoldings = 0;
        }
    }

    public static ActionResult investStockMarket(GameState s, long amount) {
        if (amount <= 0) return ActionResult.fail(s, "Enter a positive amount.");
        if (s.player().treasury < amount) return ActionResult.fail(s, "Not enough treasury.");
        s.player().treasury -= amount;
        s.stockHoldings += amount;
        addNews(s, "Treasury invested $" + (amount / 1_000_000L) + "M into the national bourse.");
        return ActionResult.ok(s);
    }

    public static ActionResult sellStockHoldings(GameState s) {
        if (s.stockHoldings <= 0) return ActionResult.fail(s, "No holdings to sell.");
        long proceeds = s.stockHoldings;
        s.player().treasury += proceeds;
        s.stockHoldings = 0;
        addNews(s, "Liquidated market holdings for $" + (proceeds / 1_000_000L) + "M.");
        return ActionResult.ok(s);
    }

    public static ActionResult fundCyberDefense(GameState s) {
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Need $3M to upgrade cyber defenses.");
        s.player().treasury -= cost;
        s.cyberDefense = clamp(s.cyberDefense + 12, 0, 100);
        addNews(s, "National cyber-defense grid hardened (now " + s.cyberDefense + ").");
        return ActionResult.ok(s);
    }

    private static void tickCyber(GameState s, Random rng) {
        if (s.cyberDefense > 0) s.cyberDefense = Math.max(0, s.cyberDefense - 1); // slow decay
        if (rng.nextInt(100) < 6) { // cyber attack attempt
            if (rng.nextInt(100) < s.cyberDefense) {
                addNews(s, "Cyber attack DETECTED and repelled by national defense grid.");
            } else {
                int dmg = 2 + rng.nextInt(5);
                s.player().treasury -= 1_500_000L;
                s.player().approval = Math.max(0, s.player().approval - dmg);
                s.cyberDefense = clamp(s.cyberDefense - 5, 0, 100);
                addNews(s, "CYBER BREACH! Ministries hacked: -$1.5M, -" + dmg + " approval.");
            }
        }
    }

    private static void tickOutbreak(GameState s, Random rng) {
        if (s.outbreakSeverity > 0) {
            int recovery = 3 + s.healthcareRating / 20;
            s.outbreakSeverity = Math.max(0, s.outbreakSeverity - recovery);
            s.player().approval = Math.max(0, s.player().approval - s.outbreakSeverity / 25);
            if (s.outbreakSeverity == 0) addNews(s, "Disease outbreak declared OVER. Recovery underway.");
        } else if (rng.nextInt(100) < 4) {
            s.outbreakSeverity = 30 + rng.nextInt(40);
            addNews(s, "DISEASE OUTBREAK! Severity " + s.outbreakSeverity + ". Respond from Health menu.");
        }
    }

    public static ActionResult respondOutbreak(GameState s, int mode) {
        if (s.outbreakSeverity <= 0) return ActionResult.fail(s, "No active outbreak.");
        switch (mode) {
            case 0: // lockdown
                s.outbreakSeverity = Math.max(0, s.outbreakSeverity - 40);
                s.player().gdp = Math.max(0, s.player().gdp - s.player().gdp / 20);
                s.player().approval = Math.max(0, s.player().approval - 3);
                addNews(s, "Nationwide lockdown ordered: outbreak suppressed, economy hit.");
                break;
            case 1: // vaccine drive
                if (s.player().treasury < 5_000_000L) return ActionResult.fail(s, "Vaccine drive costs $5M.");
                s.player().treasury -= 5_000_000L;
                s.outbreakSeverity = Math.max(0, s.outbreakSeverity - 55);
                s.player().approval = clamp(s.player().approval + 2, 0, 100);
                addNews(s, "Emergency vaccine drive launched: outbreak curbed, public reassured.");
                break;
            default: // ride it out
                s.outbreakSeverity = Math.max(0, s.outbreakSeverity - 10);
                s.player().approval = Math.max(0, s.player().approval - 6);
                addNews(s, "Government rides out the outbreak. Public alarmed.");
                break;
        }
        return ActionResult.ok(s);
    }

    private static void tickNationalPride(GameState s) {
        int target = 40 + (s.player().approval - 50) / 4 + s.culturalInfluence / 5 - (s.outbreakSeverity > 0 ? 10 : 0);
        target = clamp(target, 0, 100);
        if (s.nationalPride < target) s.nationalPride++;
        else if (s.nationalPride > target) s.nationalPride--;
        if (s.nationalPride > 70) s.happinessIndex = clamp(s.happinessIndex + 1, 0, 100);
    }

    public static ActionResult hostSportsEvent(GameState s, boolean won) {
        if (s.month - s.lastSportsMonth < 4) return ActionResult.fail(s, "Next sporting event available in " + (4 - (s.month - s.lastSportsMonth)) + " mo.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Hosting costs $2M.");
        s.player().treasury -= cost;
        s.lastSportsMonth = s.month;
        if (won) {
            s.nationalPride = clamp(s.nationalPride + 15, 0, 100);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "NATIONAL TEAM WINS! Pride surges, the nation celebrates.");
        } else {
            s.nationalPride = Math.max(0, s.nationalPride - 5);
            addNews(s, "National team falls short, but the games went smoothly.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult playLottery(GameState s, int guess, int draw) {
        if (s.month - s.lastLotteryMonth < 1) return ActionResult.fail(s, "One national draw per month.");
        s.lastLotteryMonth = s.month;
        long ticketRevenue = 1_500_000L; // sales boost treasury
        s.player().treasury += ticketRevenue;
        if (guess == draw) {
            long jackpot = 4_000_000L;
            s.player().treasury -= jackpot; // state pays out
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "LOTTERY JACKPOT WON! State pays out $4M, citizens thrilled.");
        } else {
            addNews(s, "National lottery draw complete. Ticket sales +$1.5M to treasury.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 68 systems =====

    private static void tickBiodiversity(GameState s) {
        int target = 25 + (60 - s.pollution) / 3 + s.wildlifeReserves * 6 + s.heritageSiteCount * 2;
        target = clamp(target, 0, 100);
        if (s.biodiversityIndex < target) s.biodiversityIndex++;
        else if (s.biodiversityIndex > target) s.biodiversityIndex--;
        if (s.biodiversityIndex > 70) s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
    }

    public static ActionResult establishWildlifeReserve(GameState s) {
        if (s.wildlifeReserves >= 5) return ActionResult.fail(s, "Maximum 5 reserves established.");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A reserve costs $4M.");
        s.player().treasury -= cost;
        s.wildlifeReserves++;
        s.pollution = Math.max(0, s.pollution - 2);
        addNews(s, "Wildlife reserve #" + s.wildlifeReserves + " established. Biodiversity protected.");
        return ActionResult.ok(s);
    }

    private static void tickRecidivism(GameState s) {
        int target = 55 - s.ruleOfLaw / 4 - s.educationIndex / 5 - (s.rehabProgramActive ? 15 : 0);
        target = clamp(target, 5, 90);
        if (s.recidivismRate < target) s.recidivismRate++;
        else if (s.recidivismRate > target) s.recidivismRate--;
        if (s.rehabProgramActive) s.player().treasury -= 800_000L;
        if (s.recidivismRate < 25) s.ruleOfLaw = clamp(s.ruleOfLaw + 1, 0, 100);
    }

    public static ActionResult fundRehabPrograms(GameState s, boolean on) {
        if (on && s.player().treasury < 2_000_000L) return ActionResult.fail(s, "Startup cost $2M.");
        if (on) s.player().treasury -= 2_000_000L;
        s.rehabProgramActive = on;
        addNews(s, on ? "Prisoner rehabilitation programs launched ($800K/mo)." : "Rehabilitation programs wound down.");
        return ActionResult.ok(s);
    }

    private static void tickMentalHealth(GameState s) {
        int target = 35 + s.healthcareRating / 4 + (s.happinessIndex - 50) / 5
                - (s.unemploymentRate > 15 ? 10 : 0) + (s.mentalHealthProgramActive ? 12 : 0);
        target = clamp(target, 0, 100);
        if (s.mentalHealthIndex < target) s.mentalHealthIndex++;
        else if (s.mentalHealthIndex > target) s.mentalHealthIndex--;
        if (s.mentalHealthProgramActive) s.player().treasury -= 600_000L;
        if (s.mentalHealthIndex > 70) s.player().approval = clamp(s.player().approval + 1, 0, 100);
        else if (s.mentalHealthIndex < 30) s.happinessIndex = Math.max(0, s.happinessIndex - 1);
    }

    public static ActionResult launchMentalHealthProgram(GameState s, boolean on) {
        if (on && s.player().treasury < 2_500_000L) return ActionResult.fail(s, "Startup cost $2.5M.");
        if (on) s.player().treasury -= 2_500_000L;
        s.mentalHealthProgramActive = on;
        addNews(s, on ? "National mental health initiative launched ($600K/mo)." : "Mental health initiative ended.");
        return ActionResult.ok(s);
    }

    private static void tickGenderEquality(GameState s) {
        int target = 30 + s.civilLiberties / 3 + s.educationIndex / 5;
        target = clamp(target, 0, 100);
        if (s.genderEqualityIndex < target) s.genderEqualityIndex++;
        else if (s.genderEqualityIndex > target) s.genderEqualityIndex--;
        if (s.genderEqualityIndex > 65) s.player().gdp += s.player().gdp / 500; // wider labor force
    }

    public static ActionResult pushGenderEquality(GameState s) {
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Equality program costs $1.5M.");
        s.player().treasury -= cost;
        s.genderEqualityIndex = clamp(s.genderEqualityIndex + 8, 0, 100);
        s.civilLiberties = clamp(s.civilLiberties + 2, 0, 100);
        addNews(s, "Gender equality reforms enacted (index now " + s.genderEqualityIndex + ").");
        return ActionResult.ok(s);
    }

    public static ActionResult hostEsportsTournament(GameState s, int score) {
        if (s.month - s.lastEsportsMonth < 3) return ActionResult.fail(s, "Next tournament in " + (3 - (s.month - s.lastEsportsMonth)) + " mo.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Hosting costs $1M.");
        s.player().treasury -= cost;
        s.lastEsportsMonth = s.month;
        s.demoYouth = clamp(s.demoYouth + score, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + score / 2, 0, 100);
        s.nationalPride = clamp(s.nationalPride + score, 0, 100);
        addNews(s, "National esports tournament drew huge crowds! Youth engagement +" + score + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult hostCulinaryFestival(GameState s, boolean great) {
        if (s.month - s.lastCulinaryMonth < 4) return ActionResult.fail(s, "Next festival in " + (4 - (s.month - s.lastCulinaryMonth)) + " mo.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $1.5M.");
        s.player().treasury -= cost;
        s.lastCulinaryMonth = s.month;
        if (great) {
            s.culturalInfluence = clamp(s.culturalInfluence + 6, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 8, 0, 100);
            s.happinessIndex = clamp(s.happinessIndex + 4, 0, 100);
            addNews(s, "Culinary festival is a triumph! Soft power and tourism soar.");
        } else {
            s.happinessIndex = clamp(s.happinessIndex + 1, 0, 100);
            addNews(s, "Culinary festival held — a pleasant if modest affair.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 69 systems =====

    private static void tickAddiction(GameState s) {
        int target = 30 - (s.treatmentProgramActive ? 12 : 0) - s.mentalHealthIndex / 8
                + (s.unemploymentRate > 15 ? 8 : 0) - s.healthcareRating / 12;
        target = clamp(target, 2, 90);
        if (s.addictionRate < target) s.addictionRate++;
        else if (s.addictionRate > target) s.addictionRate--;
        if (s.treatmentProgramActive) s.player().treasury -= 700_000L;
        if (s.addictionRate > 40) s.player().approval = Math.max(0, s.player().approval - 1);
    }

    public static ActionResult setTreatmentProgram(GameState s, boolean on) {
        if (on && s.player().treasury < 2_000_000L) return ActionResult.fail(s, "Startup cost $2M.");
        if (on) s.player().treasury -= 2_000_000L;
        s.treatmentProgramActive = on;
        addNews(s, on ? "Addiction treatment & harm-reduction program launched ($700K/mo)." : "Treatment program ended.");
        return ActionResult.ok(s);
    }

    public static ActionResult drugCrackdown(GameState s) {
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Crackdown costs $1.5M.");
        s.player().treasury -= cost;
        s.addictionRate = Math.max(2, s.addictionRate - 10);
        s.civilLiberties = Math.max(0, s.civilLiberties - 3);
        addNews(s, "Drug enforcement crackdown: addiction down, but civil liberties strained.");
        return ActionResult.ok(s);
    }

    private static void tickStartups(GameState s) {
        int target = 20 + s.broadbandCoverage / 4 + s.educationIndex / 5 + (s.genderEqualityIndex > 60 ? 5 : 0)
                - (s.corruption > 50 ? 8 : 0) - (s.ruleOfLaw < 40 ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.startupIndex < target) s.startupIndex++;
        else if (s.startupIndex > target) s.startupIndex--;
        if (s.startupIndex > 60) { s.player().gdp += s.player().gdp / 400; }
    }

    public static ActionResult fundIncubator(GameState s) {
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "An incubator costs $2.5M.");
        s.player().treasury -= cost;
        s.startupIndex = clamp(s.startupIndex + 10, 0, 100);
        addNews(s, "Startup incubator opened — entrepreneurship index up.");
        return ActionResult.ok(s);
    }

    public static ActionResult holdPitchCompetition(GameState s, int quality) {
        // quality 0..3 from mini-game
        s.startupIndex = clamp(s.startupIndex + quality * 2, 0, 100);
        if (quality >= 2) s.player().gdp += 30_000_000L;
        addNews(s, "National pitch competition held. Innovation buzz +" + (quality * 2) + ".");
        return ActionResult.ok(s);
    }

    private static void tickAutomation(GameState s) {
        // Higher automation lifts GDP but pushes unemployment unless retraining funded.
        if (s.automationLevel > 0) {
            s.player().gdp += (long) s.automationLevel * (s.player().gdp / 600);
            if (!s.retrainingFunded) s.unemploymentRate = clamp(s.unemploymentRate + (s.automationLevel >= 2 ? 1 : 0), 2, 60);
        }
        if (s.retrainingFunded) s.player().treasury -= 500_000L;
    }

    public static ActionResult setAutomationLevel(GameState s, int level) {
        level = clamp(level, 0, 3);
        s.automationLevel = level;
        addNews(s, "Industrial automation set to level " + level + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult setRetraining(GameState s, boolean on) {
        if (on && s.player().treasury < 1_500_000L) return ActionResult.fail(s, "Retraining setup costs $1.5M.");
        if (on) s.player().treasury -= 1_500_000L;
        s.retrainingFunded = on;
        addNews(s, on ? "Worker retraining funded ($500K/mo) — automation won't spike unemployment." : "Retraining program ended.");
        return ActionResult.ok(s);
    }

    private static void tickOrganDonor(GameState s) {
        int target = 25 + s.healthcareRating / 4 + s.educationIndex / 6 + (s.player().approval > 60 ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.organDonorRate < target) s.organDonorRate++;
        else if (s.organDonorRate > target) s.organDonorRate--;
        if (s.organDonorRate > 60) s.healthcareRating = clamp(s.healthcareRating + 1, 0, 100);
    }

    public static ActionResult runDonorDrive(GameState s) {
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A donor drive costs $800K.");
        s.player().treasury -= cost;
        s.organDonorRate = clamp(s.organDonorRate + 8, 0, 100);
        addNews(s, "Organ donor registration drive boosts sign-ups.");
        return ActionResult.ok(s);
    }

    private static void tickBroadband(GameState s) {
        // Drifts up slowly toward investment-set ceiling; high coverage aids education & GDP.
        if (s.broadbandCoverage > 80) s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
        if (s.broadbandCoverage > 0 && s.broadbandCoverage < 100 && s.month % 3 == 0)
            s.broadbandCoverage = Math.max(0, s.broadbandCoverage - 1); // infrastructure decay
    }

    public static ActionResult expandBroadband(GameState s) {
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Network expansion costs $3M.");
        s.player().treasury -= cost;
        s.broadbandCoverage = clamp(s.broadbandCoverage + 12, 0, 100);
        addNews(s, "National broadband expanded to " + s.broadbandCoverage + "% coverage.");
        return ActionResult.ok(s);
    }

    private static void tickRenewables(GameState s) {
        if (s.renewableShare > 50) s.pollution = Math.max(0, s.pollution - (s.month % 2 == 0 ? 1 : 0));
        s.energyIndex = clamp(s.energyIndex + (s.renewableShare > 60 ? 1 : 0), 0, 100);
    }

    public static ActionResult investRenewables(GameState s) {
        long cost = 3_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Renewable buildout costs $3.5M.");
        s.player().treasury -= cost;
        s.renewableShare = clamp(s.renewableShare + 10, 0, 100);
        s.pollution = Math.max(0, s.pollution - 3);
        addNews(s, "Renewable energy share now " + s.renewableShare + "% — emissions falling.");
        return ActionResult.ok(s);
    }

    // ===== Round 70 systems =====

    private static void tickReputation(GameState s) {
        int target = 30 + s.culturalInfluence / 4 + s.civilLiberties / 5 + s.filmIndustryLevel * 3
                - (s.warCrimesAgainstPlayer ? 15 : 0) - s.corruption / 5;
        target = clamp(target, 0, 100);
        if (s.reputationIndex < target) s.reputationIndex++;
        else if (s.reputationIndex > target) s.reputationIndex--;
        if (s.reputationIndex > 70) s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
    }

    public static ActionResult runPrCampaign(GameState s) {
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A global PR campaign costs $2M.");
        s.player().treasury -= cost;
        s.reputationIndex = clamp(s.reputationIndex + 8, 0, 100);
        addNews(s, "International PR campaign lifts global standing to " + s.reputationIndex + ".");
        return ActionResult.ok(s);
    }

    private static void tickUniversities(GameState s) {
        if (s.universityCount > 0) {
            s.educationIndex = clamp(s.educationIndex + (s.month % 2 == 0 ? 1 : 0), 0, 100);
            s.patentIndex = clamp(s.patentIndex + (s.month % 3 == 0 ? 1 : 0), 0, 100);
            s.player().treasury -= (long) s.universityCount * 300_000L; // upkeep
        }
    }

    public static ActionResult buildUniversity(GameState s) {
        if (s.universityCount >= 6) return ActionResult.fail(s, "Maximum 6 universities.");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A university costs $5M.");
        s.player().treasury -= cost;
        s.universityCount++;
        s.educationIndex = clamp(s.educationIndex + 3, 0, 100);
        addNews(s, "University #" + s.universityCount + " founded — education & research rising.");
        return ActionResult.ok(s);
    }

    private static void tickPorts(GameState s) {
        if (s.portLevel > 0) {
            long revenue = (long) s.portLevel * 600_000L;
            s.player().treasury += revenue;
            s.player().gdp += (long) s.portLevel * (s.player().gdp / 1000);
        }
    }

    public static ActionResult upgradePort(GameState s) {
        if (s.portLevel >= 3) return ActionResult.fail(s, "Ports already at maximum capacity.");
        long cost = 4_000_000L * (s.portLevel + 1);
        if (s.player().treasury < cost) return ActionResult.fail(s, "Port upgrade costs $" + (cost / 1_000_000L) + "M.");
        s.player().treasury -= cost;
        s.portLevel++;
        addNews(s, "Seaport upgraded to level " + s.portLevel + " — trade capacity expanded.");
        return ActionResult.ok(s);
    }

    private static void tickSovereignWealth(GameState s) {
        if (s.swfBalance > 0) {
            long ret = s.swfBalance / 200; // ~0.5% monthly, tied to market health
            if (s.stockIndex < 800) ret = -ret / 2; // downturn drags the fund
            s.swfBalance += ret;
            if (s.swfBalance < 0) s.swfBalance = 0;
        }
    }

    public static ActionResult swfDeposit(GameState s, long amount) {
        if (amount <= 0) return ActionResult.fail(s, "Enter a positive amount.");
        if (s.player().treasury < amount) return ActionResult.fail(s, "Not enough treasury.");
        s.player().treasury -= amount;
        s.swfBalance += amount;
        addNews(s, "Deposited $" + (amount / 1_000_000L) + "M into the Sovereign Wealth Fund.");
        return ActionResult.ok(s);
    }

    public static ActionResult swfWithdraw(GameState s, long amount) {
        if (amount <= 0) return ActionResult.fail(s, "Enter a positive amount.");
        if (s.swfBalance < amount) return ActionResult.fail(s, "Fund balance too low.");
        s.swfBalance -= amount;
        s.player().treasury += amount;
        addNews(s, "Withdrew $" + (amount / 1_000_000L) + "M from the Sovereign Wealth Fund.");
        return ActionResult.ok(s);
    }

    private static void tickFilmIndustry(GameState s) {
        if (s.filmIndustryLevel > 0) {
            s.player().treasury += (long) s.filmIndustryLevel * 400_000L;
            s.culturalInfluence = clamp(s.culturalInfluence + (s.month % 3 == 0 ? 1 : 0), 0, 100);
        }
    }

    public static ActionResult investFilmIndustry(GameState s) {
        if (s.filmIndustryLevel >= 3) return ActionResult.fail(s, "Film industry already world-class.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Studio investment costs $3M.");
        s.player().treasury -= cost;
        s.filmIndustryLevel++;
        addNews(s, "National film industry grows to level " + s.filmIndustryLevel + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult produceBlockbuster(GameState s, boolean hit) {
        if (s.filmIndustryLevel <= 0) return ActionResult.fail(s, "Build a film industry first.");
        if (s.month - s.lastBlockbusterMonth < 3) return ActionResult.fail(s, "Next production in " + (3 - (s.month - s.lastBlockbusterMonth)) + " mo.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Production costs $2M.");
        s.player().treasury -= cost;
        s.lastBlockbusterMonth = s.month;
        if (hit) {
            s.player().treasury += 8_000_000L;
            s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            addNews(s, "BLOCKBUSTER HIT! Box office and soft power soar.");
        } else {
            addNews(s, "The film flops at the box office. A costly lesson.");
        }
        return ActionResult.ok(s);
    }

    private static void tickPatents(GameState s) {
        int target = 15 + s.educationIndex / 4 + s.universityCount * 4 + s.startupIndex / 5;
        target = clamp(target, 0, 100);
        if (s.patentIndex < target) s.patentIndex++;
        else if (s.patentIndex > target) s.patentIndex--;
        if (s.patentIndex > 60) s.player().gdp += s.player().gdp / 450;
    }

    public static ActionResult fundResearchSprint(GameState s) {
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A research sprint costs $2.5M.");
        s.player().treasury -= cost;
        s.patentIndex = clamp(s.patentIndex + 9, 0, 100);
        addNews(s, "National research sprint files a wave of new patents.");
        return ActionResult.ok(s);
    }

    // ===== Round 71 systems =====

    private static void tickCrime(GameState s) {
        int target = 50 + (s.unemploymentRate > 15 ? 10 : 0) - s.ruleOfLaw / 4 - s.educationIndex / 5
                - (s.communityPolicingActive ? 10 : 0) + s.addictionRate / 5;
        target = clamp(target, 3, 95);
        if (s.crimeRate < target) s.crimeRate++;
        else if (s.crimeRate > target) s.crimeRate--;
        if (s.communityPolicingActive) s.player().treasury -= 600_000L;
        if (s.crimeRate > 50) s.player().approval = Math.max(0, s.player().approval - 1);
        else if (s.crimeRate < 20) s.player().approval = clamp(s.player().approval + 1, 0, 100);
    }

    public static ActionResult setCommunityPolicing(GameState s, boolean on) {
        if (on && s.player().treasury < 2_000_000L) return ActionResult.fail(s, "Setup cost $2M.");
        if (on) s.player().treasury -= 2_000_000L;
        s.communityPolicingActive = on;
        addNews(s, on ? "Community policing program launched ($600K/mo)." : "Community policing wound down.");
        return ActionResult.ok(s);
    }

    public static ActionResult policeRaid(GameState s, boolean success) {
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A raid operation costs $1M.");
        s.player().treasury -= cost;
        if (success) {
            s.crimeRate = Math.max(3, s.crimeRate - 12);
            s.ruleOfLaw = clamp(s.ruleOfLaw + 3, 0, 100);
            addNews(s, "Major crime ring busted! Crime down sharply.");
        } else {
            s.crimeRate = Math.max(3, s.crimeRate - 3);
            s.civilLiberties = Math.max(0, s.civilLiberties - 2);
            addNews(s, "Raid yields little; critics decry heavy-handed tactics.");
        }
        return ActionResult.ok(s);
    }

    private static void tickCentralBank(GameState s) {
        if (s.centralBankIndependent) {
            // auto-stabilizes inflation toward a healthy band
            if (s.inflation > 10) s.inflation = Math.max(0, s.inflation - 1);
            else if (s.inflation < 4) s.inflation = s.inflation + 1;
            if (s.month % 6 == 0 && s.creditRating.ordinal() < CreditRating.values().length - 1)
                s.creditRating = CreditRating.values()[s.creditRating.ordinal() + 1];
        }
    }

    public static ActionResult setCentralBankIndependence(GameState s, boolean independent) {
        s.centralBankIndependent = independent;
        if (independent) {
            s.reputationIndex = clamp(s.reputationIndex + 5, 0, 100);
            addNews(s, "Central bank granted independence — markets reassured, but you cede rate control.");
        } else {
            s.reputationIndex = Math.max(0, s.reputationIndex - 5);
            addNews(s, "Central bank brought under government control — rate levers reclaimed, markets wary.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult buildSeaWall(GameState s) {
        if (s.seaWallLevel >= 3) return ActionResult.fail(s, "Coastal defenses already maxed.");
        long cost = 3_000_000L * (s.seaWallLevel + 1);
        if (s.player().treasury < cost) return ActionResult.fail(s, "Sea wall costs $" + (cost / 1_000_000L) + "M.");
        s.player().treasury -= cost;
        s.seaWallLevel++;
        addNews(s, "Coastal defenses upgraded to level " + s.seaWallLevel + " — flood damage reduced.");
        return ActionResult.ok(s);
    }

    private static void tickRuralDev(GameState s) {
        int target = 30 + s.transportLevel * 5 + s.broadbandCoverage / 5 + (s.foodSecurity > 60 ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.ruralDevIndex < target) s.ruralDevIndex++;
        else if (s.ruralDevIndex > target) s.ruralDevIndex--;
        if (s.ruralDevIndex > 60) s.demoRural = clamp(s.demoRural + 1, 0, 100);
        else if (s.ruralDevIndex < 30) s.demoRural = clamp(s.demoRural - 1, 0, 100);
    }

    public static ActionResult investRuralDevelopment(GameState s) {
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Rural development costs $2.5M.");
        s.player().treasury -= cost;
        s.ruralDevIndex = clamp(s.ruralDevIndex + 9, 0, 100);
        s.foodSecurity = clamp(s.foodSecurity + 3, 0, 100);
        addNews(s, "Rural development package: roads, clinics, and farms upgraded.");
        return ActionResult.ok(s);
    }

    private static void tickUrbanPlanning(GameState s) {
        int target = 30 + s.transportLevel * 5 + (s.housingIndex > 60 ? 8 : 0) - (s.pollution > 60 ? 8 : 0);
        target = clamp(target, 0, 100);
        if (s.urbanPlanningIndex < target) s.urbanPlanningIndex++;
        else if (s.urbanPlanningIndex > target) s.urbanPlanningIndex--;
        if (s.urbanPlanningIndex > 60) { s.demoUrban = clamp(s.demoUrban + 1, 0, 100); s.pollution = Math.max(0, s.pollution - (s.month % 3 == 0 ? 1 : 0)); }
    }

    public static ActionResult investUrbanPlanning(GameState s) {
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Urban planning costs $2.5M.");
        s.player().treasury -= cost;
        s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 9, 0, 100);
        s.housingIndex = clamp(s.housingIndex + 3, 0, 100);
        addNews(s, "Smart urban planning: zoning, parks, and transit corridors improved.");
        return ActionResult.ok(s);
    }

    private static void tickSatellites(GameState s) {
        if (s.satelliteCount > 0) {
            s.cyberDefense = clamp(s.cyberDefense + (s.month % 4 == 0 ? 1 : 0), 0, 100);
            if (s.broadbandCoverage < 100 && s.month % 2 == 0)
                s.broadbandCoverage = clamp(s.broadbandCoverage + 1, 0, 100); // offsets decay
        }
    }

    public static ActionResult launchSatellite(GameState s, boolean success) {
        if (s.satelliteCount >= 4) return ActionResult.fail(s, "Orbital network already complete (4 satellites).");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A launch costs $4M.");
        s.player().treasury -= cost;
        if (success) {
            s.satelliteCount++;
            s.broadbandCoverage = clamp(s.broadbandCoverage + 5, 0, 100);
            addNews(s, "Satellite #" + s.satelliteCount + " in orbit! Comms and surveillance improved.");
        } else {
            addNews(s, "Launch failure! The rocket was lost on ascent.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 72 systems =====

    private static void tickPressFreedom(GameState s) {
        int target = 20 + s.civilLiberties / 2 - (s.surveillanceActive ? 12 : 0) - s.corruption / 5;
        target = clamp(target, 0, 100);
        if (s.pressFreedomIndex < target) s.pressFreedomIndex++;
        else if (s.pressFreedomIndex > target) s.pressFreedomIndex--;
        if (s.pressFreedomIndex > 65) s.reputationIndex = clamp(s.reputationIndex + (s.month % 3 == 0 ? 1 : 0), 0, 100);
        else if (s.pressFreedomIndex < 30) s.reputationIndex = Math.max(0, s.reputationIndex - (s.month % 3 == 0 ? 1 : 0));
    }

    public static ActionResult setPressPolicy(GameState s, boolean free) {
        if (free) {
            s.pressFreedomIndex = clamp(s.pressFreedomIndex + 10, 0, 100);
            s.civilLiberties = clamp(s.civilLiberties + 2, 0, 100);
            s.corruption = Math.max(0, s.corruption - 2);
            addNews(s, "Media deregulated — press freedom rises, scrutiny intensifies.");
        } else {
            s.pressFreedomIndex = Math.max(0, s.pressFreedomIndex - 12);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            s.civilLiberties = Math.max(0, s.civilLiberties - 3);
            addNews(s, "State tightens media control — short-term approval up, liberties down.");
        }
        return ActionResult.ok(s);
    }

    private static void tickJudiciary(GameState s) {
        if (s.judiciaryIndependence > 60) s.ruleOfLaw = clamp(s.ruleOfLaw + (s.month % 3 == 0 ? 1 : 0), 0, 100);
        else if (s.judiciaryIndependence < 30) s.corruption = clamp(s.corruption + (s.month % 4 == 0 ? 1 : 0), 0, 100);
    }

    public static ActionResult appointJustice(GameState s, boolean impartial) {
        if (s.month - s.lastJusticeMonth < 6) return ActionResult.fail(s, "No vacancy yet (next in " + (6 - (s.month - s.lastJusticeMonth)) + " mo).");
        s.lastJusticeMonth = s.month;
        if (impartial) {
            s.judiciaryIndependence = clamp(s.judiciaryIndependence + 10, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "An impartial jurist is confirmed — judicial independence strengthened.");
        } else {
            s.judiciaryIndependence = Math.max(0, s.judiciaryIndependence - 10);
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "A loyalist is appointed to the bench — independence erodes.");
        }
        return ActionResult.ok(s);
    }

    private static void tickForestCover(GameState s) {
        if (s.forestCover > 50) { s.pollution = Math.max(0, s.pollution - (s.month % 2 == 0 ? 1 : 0)); s.biodiversityIndex = clamp(s.biodiversityIndex + (s.month % 4 == 0 ? 1 : 0), 0, 100); }
        if (s.pollution > 70 && s.forestCover > 0 && s.month % 5 == 0) s.forestCover--; // degradation
    }

    public static ActionResult plantForests(GameState s) {
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A reforestation drive costs $2M.");
        s.player().treasury -= cost;
        s.forestCover = clamp(s.forestCover + 10, 0, 100);
        s.pollution = Math.max(0, s.pollution - 2);
        addNews(s, "National reforestation drive: forest cover now " + s.forestCover + "%.");
        return ActionResult.ok(s);
    }

    private static void tickBiotech(GameState s) {
        if (s.biotechLevel > 0) {
            s.player().treasury -= (long) s.biotechLevel * 400_000L; // upkeep
            s.patentIndex = clamp(s.patentIndex + (s.month % 3 == 0 ? 1 : 0), 0, 100);
            if (s.outbreakSeverity > 0) s.outbreakSeverity = Math.max(0, s.outbreakSeverity - s.biotechLevel); // faster recovery
        }
    }

    public static ActionResult investBiotech(GameState s) {
        if (s.biotechLevel >= 3) return ActionResult.fail(s, "Biotech sector already world-leading.");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Biotech investment costs $4M.");
        s.player().treasury -= cost;
        s.biotechLevel++;
        s.healthcareRating = clamp(s.healthcareRating + 4, 0, 100);
        addNews(s, "Biotech sector grows to level " + s.biotechLevel + " — health & research advance.");
        return ActionResult.ok(s);
    }

    private static void tickCurrencyStrength(GameState s) {
        int target = 40 + (s.inflation < 8 ? 10 : -10) + (s.centralBankIndependent ? 8 : 0)
                + (int) Math.min(20, s.player().gdp / 2_000_000_000L);
        target = clamp(target, 0, 100);
        if (s.currencyStrength < target) s.currencyStrength++;
        else if (s.currencyStrength > target) s.currencyStrength--;
        if (s.currencyStrength < 30) s.inflation = clamp(s.inflation + (s.month % 3 == 0 ? 1 : 0), 0, 100); // weak currency imports inflation
    }

    public static ActionResult currencyIntervention(GameState s) {
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A market intervention costs $3M.");
        s.player().treasury -= cost;
        s.currencyStrength = clamp(s.currencyStrength + 8, 0, 100);
        addNews(s, "Central reserves deployed to defend the currency (strength " + s.currencyStrength + ").");
        return ActionResult.ok(s);
    }

    private static void tickIndustrialBase(GameState s) {
        int target = clamp(20 + s.educationIndex / 4 + s.portLevel * 6 + (s.energyIndex > 60 ? 6 : 0), 0, 100);
        if (s.industrialIndex < target) s.industrialIndex++;
        else if (s.industrialIndex > target) s.industrialIndex--;
        if (s.industrialIndex > 60) { s.player().gdp += s.player().gdp / 500; s.unemploymentRate = clamp(s.unemploymentRate - (s.month % 4 == 0 ? 1 : 0), 2, 60); }
    }

    public static ActionResult buildFactories(GameState s) {
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A factory program costs $3M.");
        s.player().treasury -= cost;
        s.industrialIndex = clamp(s.industrialIndex + 9, 0, 100);
        s.pollution = clamp(s.pollution + 2, 0, 100);
        addNews(s, "New factories open — industrial base and jobs grow (some pollution).");
        return ActionResult.ok(s);
    }

    // ===== Round 73 systems =====

    private static void tickFertility(GameState s) {
        int target = 35 + (s.familyIncentivesActive ? 15 : 0) + s.housingIndex / 6 + (s.mentalHealthIndex > 60 ? 5 : 0)
                - (s.unemploymentRate > 15 ? 8 : 0);
        target = clamp(target, 10, 90);
        if (s.fertilityRate < target) s.fertilityRate++;
        else if (s.fertilityRate > target) s.fertilityRate--;
        if (s.familyIncentivesActive) s.player().treasury -= 900_000L;
        if (s.fertilityRate > 60) s.demoYouth = clamp(s.demoYouth + (s.month % 4 == 0 ? 1 : 0), 0, 100);
        else if (s.fertilityRate < 30) s.demoElderly = clamp(s.demoElderly + (s.month % 4 == 0 ? 1 : 0), 0, 100);
    }

    public static ActionResult setFamilyIncentives(GameState s, boolean on) {
        if (on && s.player().treasury < 2_500_000L) return ActionResult.fail(s, "Setup cost $2.5M.");
        if (on) s.player().treasury -= 2_500_000L;
        s.familyIncentivesActive = on;
        addNews(s, on ? "Family incentives launched (child benefits, $900K/mo)." : "Family incentive program ended.");
        return ActionResult.ok(s);
    }

    private static void tickHospitals(GameState s) {
        s.player().treasury -= (long) s.hospitalCount * 200_000L; // upkeep
        int capTarget = clamp(35 + s.hospitalCount * 8, 0, 100);
        if (s.healthcareRating < capTarget) s.healthcareRating = clamp(s.healthcareRating + (s.month % 2 == 0 ? 1 : 0), 0, 100);
    }

    public static ActionResult buildHospital(GameState s) {
        if (s.hospitalCount >= 8) return ActionResult.fail(s, "Maximum 8 hospitals in the network.");
        long cost = 3_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A hospital costs $3.5M.");
        s.player().treasury -= cost;
        s.hospitalCount++;
        s.healthcareRating = clamp(s.healthcareRating + 3, 0, 100);
        addNews(s, "Hospital #" + s.hospitalCount + " opened — healthcare capacity expanded.");
        return ActionResult.ok(s);
    }

    private static void tickBigTech(GameState s) {
        int target = 30 + s.startupIndex / 4 + s.broadbandCoverage / 5 + s.patentIndex / 6;
        target = clamp(target, 0, 100);
        if (s.bigTechPower < target) s.bigTechPower++;
        else if (s.bigTechPower > target) s.bigTechPower--;
        if (s.bigTechPower > 70) { s.player().gdp += s.player().gdp / 350; s.civilLiberties = Math.max(0, s.civilLiberties - (s.month % 5 == 0 ? 1 : 0)); }
    }

    public static ActionResult regulateBigTech(GameState s) {
        s.bigTechPower = Math.max(0, s.bigTechPower - 12);
        s.civilLiberties = clamp(s.civilLiberties + 3, 0, 100);
        s.player().treasury += 2_000_000L; // antitrust fines
        addNews(s, "Antitrust action curbs big tech: privacy up, fines collected, growth tempered.");
        return ActionResult.ok(s);
    }

    public static ActionResult deregulateBigTech(GameState s) {
        s.bigTechPower = clamp(s.bigTechPower + 10, 0, 100);
        s.startupIndex = clamp(s.startupIndex + 4, 0, 100);
        addNews(s, "Tech sector deregulated — innovation accelerates, oversight loosens.");
        return ActionResult.ok(s);
    }

    private static void tickInclusion(GameState s) {
        int target = 30 + s.genderEqualityIndex / 4 + s.civilLiberties / 5 + (s.mentalHealthIndex > 60 ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.inclusionIndex < target) s.inclusionIndex++;
        else if (s.inclusionIndex > target) s.inclusionIndex--;
        if (s.inclusionIndex > 65) s.happinessIndex = clamp(s.happinessIndex + (s.month % 3 == 0 ? 1 : 0), 0, 100);
    }

    public static ActionResult fundInclusionProgram(GameState s) {
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "An inclusion program costs $1.5M.");
        s.player().treasury -= cost;
        s.inclusionIndex = clamp(s.inclusionIndex + 9, 0, 100);
        s.player().approval = clamp(s.player().approval + 2, 0, 100);
        addNews(s, "Accessibility & social inclusion program funded — communities welcomed.");
        return ActionResult.ok(s);
    }

    private static void tickFisheries(GameState s) {
        // Quota pressure depletes stocks; closed seasons let them recover.
        if (s.fishingQuota == 2) s.fisheryHealth = Math.max(0, s.fisheryHealth - 2);
        else if (s.fishingQuota == 1) { if (s.fisheryHealth < 60 && s.month % 3 == 0) s.fisheryHealth++; else if (s.fisheryHealth > 70) s.fisheryHealth--; }
        else { s.fisheryHealth = clamp(s.fisheryHealth + 2, 0, 100); }
        long catchRevenue = (long) s.fishingQuota * (s.fisheryHealth * 6_000L);
        s.player().treasury += catchRevenue;
        if (s.fisheryHealth < 25) s.foodSecurity = Math.max(0, s.foodSecurity - (s.month % 3 == 0 ? 1 : 0));
    }

    public static ActionResult setFishingQuota(GameState s, int quota) {
        s.fishingQuota = clamp(quota, 0, 2);
        addNews(s, "Fishing quota set to " + (quota == 0 ? "Closed (recovery)" : quota == 1 ? "Moderate (sustainable)" : "Aggressive (max catch)") + ".");
        return ActionResult.ok(s);
    }

    public static ActionResult launchMoonMission(GameState s, boolean success) {
        if (s.spaceProgramLevel <= 0) return ActionResult.fail(s, "Build a space program first.");
        if (s.month - s.lastMissionMonth < 6) return ActionResult.fail(s, "Next mission window in " + (6 - (s.month - s.lastMissionMonth)) + " mo.");
        long cost = 6_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A mission costs $6M.");
        s.player().treasury -= cost;
        s.lastMissionMonth = s.month;
        if (success) {
            s.reputationIndex = clamp(s.reputationIndex + 10, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 12, 0, 100);
            s.patentIndex = clamp(s.patentIndex + 5, 0, 100);
            addNews(s, "🚀 MISSION SUCCESS! The nation reaches new frontiers — pride and prestige soar.");
        } else {
            s.nationalPride = Math.max(0, s.nationalPride - 4);
            addNews(s, "Mission failure. A somber setback for the program.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult investSpaceProgram(GameState s) {
        if (s.spaceProgramLevel >= 3) return ActionResult.fail(s, "Space program already world-class.");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Space program investment costs $5M.");
        s.player().treasury -= cost;
        s.spaceProgramLevel++;
        addNews(s, "National space program advances to level " + s.spaceProgramLevel + ".");
        return ActionResult.ok(s);
    }

    // ===== Round 74 systems =====

    private static void tickNuclear(GameState s, Random rng) {
        if (s.nuclearPlants > 0) {
            s.energyIndex = clamp(s.energyIndex + (s.month % 2 == 0 ? 1 : 0), 0, 100);
            s.pollution = Math.max(0, s.pollution - (s.month % 3 == 0 ? 1 : 0));
            // small meltdown risk, mitigated by rule of law (safety culture)
            int riskPer1000 = Math.max(2, 8 - s.ruleOfLaw / 20);
            if (rng.nextInt(1000) < riskPer1000 * s.nuclearPlants) {
                s.nuclearPlants--;
                s.pollution = clamp(s.pollution + 20, 0, 100);
                s.player().approval = Math.max(0, s.player().approval - 10);
                s.player().treasury -= 5_000_000L;
                addNews(s, "☢ NUCLEAR ACCIDENT! A reactor is lost — pollution spikes, approval craters.");
            }
        }
    }

    public static ActionResult buildNuclearPlant(GameState s) {
        if (s.nuclearPlants >= 4) return ActionResult.fail(s, "Maximum 4 reactors.");
        long cost = 7_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A reactor costs $7M.");
        s.player().treasury -= cost;
        s.nuclearPlants++;
        s.energyIndex = clamp(s.energyIndex + 6, 0, 100);
        addNews(s, "Nuclear reactor #" + s.nuclearPlants + " online — clean baseload power (handle safety with care).");
        return ActionResult.ok(s);
    }

    private static void tickInequality(GameState s) {
        int target = 60 - s.landReformIndex / 4 - s.financialInclusion / 4 - (s.genderEqualityIndex > 60 ? 5 : 0)
                + (s.bigTechPower > 70 ? 8 : 0);
        target = clamp(target, 5, 95);
        if (s.inequalityIndex < target) s.inequalityIndex++;
        else if (s.inequalityIndex > target) s.inequalityIndex--;
        if (s.inequalityIndex > 70) { s.happinessIndex = Math.max(0, s.happinessIndex - (s.month % 3 == 0 ? 1 : 0)); s.crimeRate = clamp(s.crimeRate + (s.month % 4 == 0 ? 1 : 0), 0, 100); }
    }

    private static void tickLandReform(GameState s) {
        // drifts down slowly without upkeep (entrenchment), nudged by rural development
        if (s.landReformIndex > 0 && s.month % 6 == 0) s.landReformIndex--;
        if (s.landReformIndex > 60) s.demoRural = clamp(s.demoRural + (s.month % 4 == 0 ? 1 : 0), 0, 100);
    }

    public static ActionResult enactLandReform(GameState s) {
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Land reform costs $2.5M.");
        s.player().treasury -= cost;
        s.landReformIndex = clamp(s.landReformIndex + 12, 0, 100);
        s.demoRural = clamp(s.demoRural + 3, 0, 100);
        s.corruption = clamp(s.corruption + 4, 0, 100); // elite backlash / patronage
        addNews(s, "Land redistribution enacted — rural support up, but elite resistance stirs.");
        return ActionResult.ok(s);
    }

    private static void tickLifestyle(GameState s) {
        int target = 35 + s.healthcareRating / 5 + (s.mentalHealthIndex > 60 ? 5 : 0) - s.addictionRate / 6;
        target = clamp(target, 0, 100);
        if (s.lifestyleHealth < target) s.lifestyleHealth++;
        else if (s.lifestyleHealth > target) s.lifestyleHealth--;
        if (s.lifestyleHealth > 65) s.player().gdp += s.player().gdp / 700; // productive workforce
    }

    public static ActionResult runWellnessCampaign(GameState s) {
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A wellness campaign costs $1.2M.");
        s.player().treasury -= cost;
        s.lifestyleHealth = clamp(s.lifestyleHealth + 9, 0, 100);
        addNews(s, "Public wellness campaign: nutrition and fitness promoted nationwide.");
        return ActionResult.ok(s);
    }

    private static void tickFinancialInclusion(GameState s) {
        int target = 25 + s.broadbandCoverage / 4 + s.educationIndex / 5 + (s.digitalCurrencyActive ? 10 : 0);
        target = clamp(target, 0, 100);
        if (s.financialInclusion < target) s.financialInclusion++;
        else if (s.financialInclusion > target) s.financialInclusion--;
        if (s.financialInclusion > 60) s.startupIndex = clamp(s.startupIndex + (s.month % 4 == 0 ? 1 : 0), 0, 100);
    }

    public static ActionResult expandFinancialInclusion(GameState s) {
        long cost = 1_800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Financial inclusion drive costs $1.8M.");
        s.player().treasury -= cost;
        s.financialInclusion = clamp(s.financialInclusion + 9, 0, 100);
        addNews(s, "Microfinance & mobile banking expanded — more citizens join the formal economy.");
        return ActionResult.ok(s);
    }

    private static void tickReligiousHarmony(GameState s) {
        int target = 50 + s.civilLiberties / 5 + (s.inclusionIndex > 60 ? 8 : 0) - (s.inequalityIndex > 70 ? 10 : 0);
        target = clamp(target, 0, 100);
        if (s.religiousHarmony < target) s.religiousHarmony++;
        else if (s.religiousHarmony > target) s.religiousHarmony--;
        if (s.religiousHarmony < 30) s.player().approval = Math.max(0, s.player().approval - (s.month % 3 == 0 ? 1 : 0)); // unrest
    }

    public static ActionResult holdInterfaithDialogue(GameState s) {
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "An interfaith summit costs $1M.");
        s.player().treasury -= cost;
        s.religiousHarmony = clamp(s.religiousHarmony + 10, 0, 100);
        s.player().approval = clamp(s.player().approval + 1, 0, 100);
        addNews(s, "Interfaith dialogue eases tensions — communities pledge cooperation.");
        return ActionResult.ok(s);
    }

    private static void tickArtsScene(GameState s) {
        if (s.artsSceneLevel > 0) {
            s.player().treasury -= (long) s.artsSceneLevel * 250_000L; // upkeep
            s.culturalInfluence = clamp(s.culturalInfluence + (s.month % 3 == 0 ? 1 : 0), 0, 100);
            if (s.artsSceneLevel >= 2) s.tourismLevel = clamp(s.tourismLevel + (s.month % 4 == 0 ? 1 : 0), 0, 100);
        }
    }

    public static ActionResult investArtsScene(GameState s) {
        if (s.artsSceneLevel >= 3) return ActionResult.fail(s, "Performing-arts scene already world-renowned.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Arts investment costs $2M.");
        s.player().treasury -= cost;
        s.artsSceneLevel++;
        addNews(s, "Performing-arts scene grows to level " + s.artsSceneLevel + " — theatres and orchestras flourish.");
        return ActionResult.ok(s);
    }

    public static ActionResult holdArtsGala(GameState s, boolean dazzling) {
        if (s.artsSceneLevel <= 0) return ActionResult.fail(s, "Build an arts scene first.");
        if (s.month - s.lastGalaMonth < 4) return ActionResult.fail(s, "Next gala in " + (4 - (s.month - s.lastGalaMonth)) + " mo.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A gala costs $1.5M.");
        s.player().treasury -= cost;
        s.lastGalaMonth = s.month;
        if (dazzling) {
            s.culturalInfluence = clamp(s.culturalInfluence + 5, 0, 100);
            s.happinessIndex = clamp(s.happinessIndex + 4, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 5, 0, 100);
            addNews(s, "The arts gala dazzles critics — culture and joy abound!");
        } else {
            s.happinessIndex = clamp(s.happinessIndex + 1, 0, 100);
            addNews(s, "The arts gala is held to polite applause.");
        }
        return ActionResult.ok(s);
    }

    // ===== Round 75 systems =====

    private static void tickRailNetwork(GameState s) {
        if (s.railNetworkLevel > 0) {
            s.player().gdp += (long) s.railNetworkLevel * (s.player().gdp / 700);
            s.pollution = Math.max(0, s.pollution - (s.month % 4 == 0 ? 1 : 0));
            if (s.railNetworkLevel >= 2) { s.demoUrban = clamp(s.demoUrban + (s.month % 5 == 0 ? 1 : 0), 0, 100); s.demoRural = clamp(s.demoRural + (s.month % 5 == 0 ? 1 : 0), 0, 100); }
        }
    }

    public static ActionResult buildHighSpeedRail(GameState s) {
        if (s.railNetworkLevel >= 3) return ActionResult.fail(s, "Rail network already nationwide.");
        long cost = 5_000_000L * (s.railNetworkLevel + 1);
        if (s.player().treasury < cost) return ActionResult.fail(s, "Rail expansion costs $" + (cost / 1_000_000L) + "M.");
        s.player().treasury -= cost;
        s.railNetworkLevel++;
        s.tourismLevel = clamp(s.tourismLevel + 4, 0, 100);
        addNews(s, "High-speed rail expanded to level " + s.railNetworkLevel + " — cities drawn closer.");
        return ActionResult.ok(s);
    }

    private static void tickSez(GameState s) {
        if (s.sezCount > 0) {
            s.player().gdp += (long) s.sezCount * (s.player().gdp / 500);
            s.player().treasury += (long) s.sezCount * 500_000L;
            s.unemploymentRate = clamp(s.unemploymentRate - (s.month % 4 == 0 ? 1 : 0), 2, 60);
        }
    }

    public static ActionResult establishSez(GameState s) {
        if (s.sezCount >= 4) return ActionResult.fail(s, "Maximum 4 special economic zones.");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "An SEZ costs $4M to establish.");
        s.player().treasury -= cost;
        s.sezCount++;
        s.industrialIndex = clamp(s.industrialIndex + 5, 0, 100);
        addNews(s, "Special Economic Zone #" + s.sezCount + " opened — investment and jobs pour in.");
        return ActionResult.ok(s);
    }

    private static void tickCarbonTax(GameState s) {
        if (s.carbonTaxLevel > 0) {
            s.player().treasury += (long) s.carbonTaxLevel * 700_000L;
            s.pollution = Math.max(0, s.pollution - (s.month % 2 == 0 ? s.carbonTaxLevel / 2 : 0) - (s.carbonTaxLevel >= 2 ? 1 : 0));
            s.industrialIndex = Math.max(0, s.industrialIndex - (s.month % 4 == 0 ? 1 : 0)); // dampens heavy industry
        }
    }

    public static ActionResult setCarbonTax(GameState s, int level) {
        s.carbonTaxLevel = clamp(level, 0, 3);
        addNews(s, "Carbon tax set to level " + s.carbonTaxLevel + (s.carbonTaxLevel == 0 ? " (repealed)." : "."));
        return ActionResult.ok(s);
    }

    private static void tickSkilledMigration(GameState s) {
        int target = 20 + s.reputationIndex / 4 + s.universityCount * 3 + (s.civilLiberties > 60 ? 8 : 0)
                - (s.unemploymentRate > 18 ? 8 : 0);
        target = clamp(target, 0, 100);
        if (s.skilledMigrationIndex < target) s.skilledMigrationIndex++;
        else if (s.skilledMigrationIndex > target) s.skilledMigrationIndex--;
        if (s.skilledMigrationIndex > 60) { s.startupIndex = clamp(s.startupIndex + (s.month % 4 == 0 ? 1 : 0), 0, 100); s.patentIndex = clamp(s.patentIndex + (s.month % 4 == 0 ? 1 : 0), 0, 100); }
    }

    public static ActionResult promoteTalentVisa(GameState s) {
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "A talent-visa campaign costs $1.5M.");
        s.player().treasury -= cost;
        s.skilledMigrationIndex = clamp(s.skilledMigrationIndex + 9, 0, 100);
        s.educationIndex = clamp(s.educationIndex + 1, 0, 100);
        addNews(s, "Talent-visa program attracts skilled workers from abroad.");
        return ActionResult.ok(s);
    }

    private static void tickAnticorruptionAgency(GameState s) {
        if (s.anticorruptionAgencyActive) {
            s.player().treasury -= 700_000L;
            if (s.month % 2 == 0) s.corruption = Math.max(0, s.corruption - 1);
            s.ruleOfLaw = clamp(s.ruleOfLaw + (s.month % 4 == 0 ? 1 : 0), 0, 100);
        }
    }

    public static ActionResult setAnticorruptionAgency(GameState s, boolean on) {
        if (on && s.player().treasury < 2_500_000L) return ActionResult.fail(s, "Establishing the agency costs $2.5M.");
        if (on) s.player().treasury -= 2_500_000L;
        s.anticorruptionAgencyActive = on;
        addNews(s, on ? "Independent Anti-Corruption Agency established ($700K/mo) — graft steadily rooted out." : "Anti-corruption agency disbanded.");
        return ActionResult.ok(s);
    }

    private static void tickElectoralIntegrity(GameState s) {
        int target = 40 + s.ruleOfLaw / 4 + s.pressFreedomIndex / 5 - s.corruption / 4 - (s.surveillanceActive ? 5 : 0);
        target = clamp(target, 0, 100);
        if (s.electoralIntegrity < target) s.electoralIntegrity++;
        else if (s.electoralIntegrity > target) s.electoralIntegrity--;
        if (s.electoralIntegrity > 70) s.reputationIndex = clamp(s.reputationIndex + (s.month % 4 == 0 ? 1 : 0), 0, 100);
        else if (s.electoralIntegrity < 30) s.player().approval = Math.max(0, s.player().approval - (s.month % 4 == 0 ? 1 : 0));
    }

    public static ActionResult reformElections(GameState s) {
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Electoral reform costs $2M.");
        s.player().treasury -= cost;
        s.electoralIntegrity = clamp(s.electoralIntegrity + 10, 0, 100);
        s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
        addNews(s, "Electoral reforms strengthen the integrity of the vote.");
        return ActionResult.ok(s);
    }

    // Round 76 — interactive minigames

    public static ActionResult resolveCoinFlip(GameState s, boolean pickedHeads, boolean landedHeads) {
        if (s.month - s.lastCoinFlipMonth < 2) return ActionResult.fail(s, "The press is still talking about the last flip. Wait a bit.");
        s.lastCoinFlipMonth = s.month;
        if (pickedHeads == landedHeads) {
            s.coinFlipWins++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.player().treasury += 1_500_000;
            addNews(s, "🪙 Coin flip WON! Bold call paid off (+4 approval, +$1.5M).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            s.player().treasury -= 800_000;
            addNews(s, "🪙 Coin flip lost. Pundits mock the gamble (-3 approval, -$0.8M).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCabinetVote(GameState s, int yesVotes) {
        if (s.month - s.lastCabinetVoteMonth < 3) return ActionResult.fail(s, "Cabinet just voted. Cooldown 3 months.");
        s.lastCabinetVoteMonth = s.month;
        if (yesVotes >= 3) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.electoralIntegrity = clamp(s.electoralIntegrity + 1, 0, 100);
            addNews(s, "🗳️ Cabinet passes policy " + yesVotes + "-" + (5 - yesVotes) + ". Government unified.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🗳️ Cabinet REJECTS policy " + yesVotes + "-" + (5 - yesVotes) + ". Authority dented.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLotteryPick(GameState s, int matches) {
        if (s.month - s.lastLotteryPickMonth < 2) return ActionResult.fail(s, "Lottery runs every 2 months.");
        s.lastLotteryPickMonth = s.month;
        long prize = 0;
        switch (matches) {
            case 3: prize = 10_000_000L; break;
            case 2: prize = 1_500_000L; break;
            case 1: prize = 250_000L; break;
            default: prize = 0; break;
        }
        s.player().treasury += prize - 100_000L; // ticket cost
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            addNews(s, "🎰 LOTTERY JACKPOT! 3/3 match — treasury +$10M, nation celebrates.");
        } else if (matches > 0) {
            addNews(s, "🎰 Lottery: " + matches + "/3 match (+$" + (prize / 1000) + "K).");
        } else {
            addNews(s, "🎰 Lottery: no matches. Better luck next draw.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePressQuiz(GameState s, int correct) {
        if (s.month - s.lastPressQuizMonth < 2) return ActionResult.fail(s, "Press conferences cooldown 2 months.");
        s.lastPressQuizMonth = s.month;
        int delta = (correct - 1) * 3; // -3, 0, +3, +6
        s.player().approval = clamp(s.player().approval + delta, 0, 100);
        s.pressFreedomIndex = clamp(s.pressFreedomIndex + (correct >= 2 ? 1 : -1), 0, 100);
        addNews(s, "🎤 Press conference: " + correct + "/3 answers landed (" + (delta >= 0 ? "+" : "") + delta + " approval).");
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDiceDiplomacy(GameState s, int diceSum) {
        if (s.month - s.lastDiceDiploMonth < 3) return ActionResult.fail(s, "Diplomatic table cooldown 3 months.");
        s.lastDiceDiploMonth = s.month;
        if (diceSum >= 10) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎲 Dice diplomacy: " + diceSum + " — masterstroke! Rivals impressed.");
        } else if (diceSum >= 7) {
            s.reputationIndex = clamp(s.reputationIndex + 1, 0, 100);
            addNews(s, "🎲 Dice diplomacy: " + diceSum + " — modest gain at the table.");
        } else if (diceSum >= 4) {
            addNews(s, "🎲 Dice diplomacy: " + diceSum + " — talks stall.");
        } else {
            s.reputationIndex = Math.max(0, s.reputationIndex - 3);
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🎲 Dice diplomacy: " + diceSum + " — diplomatic embarrassment!");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOracle(GameState s, int verdict) {
        if (s.month - s.lastOracleMonth < 1) return ActionResult.fail(s, "The oracle rests one month.");
        s.lastOracleMonth = s.month;
        s.oracleConsultations++;
        // verdict: 0 = pessimistic, 1 = neutral, 2 = optimistic
        int d = (verdict - 1) * 2;
        s.player().approval = clamp(s.player().approval + d, 0, 100);
        s.nationalPride = clamp(s.nationalPride + d, 0, 100);
        addNews(s, "🔮 The Oracle has spoken (" + (d >= 0 ? "+" : "") + d + " morale).");
        return ActionResult.ok(s);
    }

    // Round 77 — interactive minigames

    public static ActionResult resolveDartTournament(GameState s, int score) {
        if (s.month - s.lastDartTournamentMonth < 2) return ActionResult.fail(s, "Darts tournament cooldown 2 months.");
        s.lastDartTournamentMonth = s.month;
        if (score >= 40) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🎯 Bullseye champion! Score " + score + "/50 — crowd roars.");
        } else if (score >= 25) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎯 Solid darts showing — " + score + "/50.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 1);
            addNews(s, "🎯 Embarrassing darts: " + score + "/50.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBalloonPop(GameState s, boolean lucky) {
        if (s.month - s.lastBalloonPopMonth < 2) return ActionResult.fail(s, "Balloon poll cooldown 2 months.");
        s.lastBalloonPopMonth = s.month;
        if (lucky) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🎈 Lucky balloon! Approval surge.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🎈 Wrong balloon — confetti turns to boos.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCharmGrid(GameState s, int charmsFound) {
        if (s.month - s.lastCharmGridMonth < 2) return ActionResult.fail(s, "Charm hunt cooldown 2 months.");
        s.lastCharmGridMonth = s.month;
        s.player().treasury += charmsFound * 600_000L;
        if (charmsFound >= 2) s.player().approval = clamp(s.player().approval + charmsFound, 0, 100);
        addNews(s, "🍀 Charm hunt: " + charmsFound + "/3 found (+$" + (charmsFound * 600) + "K).");
        return ActionResult.ok(s);
    }

    public static ActionResult resolveParade(GameState s, boolean perfectOrder) {
        if (s.month - s.lastParadeMonth < 3) return ActionResult.fail(s, "Royal parade cooldown 3 months.");
        s.lastParadeMonth = s.month;
        if (perfectOrder) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎺 Flawless royal parade — global press dazzled!");
        } else {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎺 Parade went on — some floats out of order.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStatue(GameState s, int criticScore) {
        if (s.month - s.lastStatueMonth < 4) return ActionResult.fail(s, "Statue commissions cooldown 4 months.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Statue costs $2M.");
        s.lastStatueMonth = s.month;
        s.player().treasury -= cost;
        s.statueCount++;
        if (criticScore >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🏛️ Statue unveiled to rave reviews (" + criticScore + "/10).");
        } else if (criticScore >= 5) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🏛️ Statue stands — reviews mixed (" + criticScore + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🏛️ Critics savage the statue (" + criticScore + "/10) — taxpayer outrage.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveThemePark(GameState s, int attractionPower) {
        if (s.month - s.lastThemeParkMonth < 6) return ActionResult.fail(s, "Theme park cooldown 6 months.");
        long cost = 8_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Theme park costs $8M.");
        s.lastThemeParkMonth = s.month;
        s.player().treasury -= cost;
        s.themeParkCount++;
        long revenue = 3_000_000L + attractionPower * 1_500_000L;
        s.player().treasury += revenue;
        s.tourismLevel = clamp(s.tourismLevel + 5 + attractionPower, 0, 100);
        s.player().approval = clamp(s.player().approval + 2 + attractionPower / 3, 0, 100);
        addNews(s, "🎢 Theme park opens! Revenue $" + (revenue / 1_000_000) + "M, tourism rising.");
        return ActionResult.ok(s);
    }

    // Round 78 — interactive minigames

    public static ActionResult resolvePancakeFlip(GameState s, int perfect) {
        if (s.month - s.lastPancakeFlipMonth < 2) return ActionResult.fail(s, "Kitchen reopens in 2 months.");
        s.lastPancakeFlipMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect, 0, 100);
        if (perfect >= 3) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🍳 Pancake masterclass! " + perfect + "/4 perfect flips.");
        } else if (perfect == 0) {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🍳 Burnt pancakes — embarrassing photos leak.");
        } else {
            addNews(s, "🍳 Breakfast TV: " + perfect + "/4 good flips.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDerby(GameState s, long bet, boolean won, int payoutMult) {
        if (s.month - s.lastDerbyMonth < 2) return ActionResult.fail(s, "Derby runs every 2 months.");
        if (s.player().treasury < bet) return ActionResult.fail(s, "Treasury cannot cover the bet.");
        s.lastDerbyMonth = s.month;
        s.player().treasury -= bet;
        if (won) {
            long prize = bet * payoutMult;
            s.player().treasury += prize;
            s.derbyWinnings++;
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐎 Royal Derby: WIN! Prize $" + (prize / 1_000_000) + "M.");
        } else {
            addNews(s, "🐎 Royal Derby: bet lost ($" + (bet / 1_000_000) + "M).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkydive(GameState s, int outcome) {
        if (s.month - s.lastSkydiveMonth < 4) return ActionResult.fail(s, "Skydive cooldown 4 months.");
        s.lastSkydiveMonth = s.month;
        // outcome: 2=perfect, 1=ok, 0=disaster
        if (outcome == 2) {
            s.player().approval = clamp(s.player().approval + 6, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            addNews(s, "🪂 Picture-perfect presidential skydive — viral moment!");
        } else if (outcome == 1) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🪂 Skydive landed safely. Crowd cheers politely.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 5);
            addNews(s, "🪂 Hard landing! Medics rush in — bad optics.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveKaraoke(GameState s, int chemistry) {
        if (s.month - s.lastKaraokeMonth < 3) return ActionResult.fail(s, "Karaoke cooldown 3 months.");
        s.lastKaraokeMonth = s.month;
        if (chemistry >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎤 Karaoke duet stuns the summit! (" + chemistry + "/10 chemistry)");
        } else if (chemistry >= 5) {
            s.reputationIndex = clamp(s.reputationIndex + 1, 0, 100);
            addNews(s, "🎤 Duet was decent (" + chemistry + "/10).");
        } else {
            s.reputationIndex = Math.max(0, s.reputationIndex - 2);
            addNews(s, "🎤 Tone-deaf disaster (" + chemistry + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMixology(GameState s, int matches) {
        if (s.month - s.lastMixologyMonth < 3) return ActionResult.fail(s, "Mixology cooldown 3 months.");
        s.lastMixologyMonth = s.month;
        s.player().approval = clamp(s.player().approval + matches * 2, 0, 100);
        if (matches == 3) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🧪 State cocktail PERFECT — bartenders worldwide adopt the recipe!");
        } else {
            addNews(s, "🧪 State cocktail: " + matches + "/3 secret-ingredient matches.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCircus(GameState s, int boxOffice) {
        if (s.month - s.lastCircusMonth < 4) return ActionResult.fail(s, "Circus cooldown 4 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Circus costs $1.5M to stage.");
        s.lastCircusMonth = s.month;
        s.player().treasury -= cost;
        long revenue = boxOffice * 700_000L;
        s.player().treasury += revenue;
        s.circusBoxOffice += boxOffice;
        s.tourismLevel = clamp(s.tourismLevel + boxOffice / 2, 0, 100);
        s.player().approval = clamp(s.player().approval + boxOffice / 2, 0, 100);
        addNews(s, "🎪 Royal Circus opens — box office " + boxOffice + "/10 ($" + (revenue / 1_000_000) + "M).");
        return ActionResult.ok(s);
    }

    // Round 79 — interactive minigames

    public static ActionResult resolveFishingTournament(GameState s, int catches) {
        if (s.month - s.lastFishingMonth < 2) return ActionResult.fail(s, "Fishing tournament cooldown 2 months.");
        s.lastFishingMonth = s.month;
        s.totalFishCaught += catches;
        if (catches >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.fisheryHealth = Math.max(0, s.fisheryHealth - 1); // small toll
            addNews(s, "🎣 Trophy catch! " + catches + "/5 — anglers cheer.");
        } else if (catches >= 2) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎣 Caught " + catches + "/5. Decent showing.");
        } else {
            addNews(s, "🎣 Empty net (" + catches + "/5).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWilliamTell(GameState s, int hits) {
        if (s.month - s.lastWilliamTellMonth < 3) return ActionResult.fail(s, "William Tell cooldown 3 months.");
        s.lastWilliamTellMonth = s.month;
        if (hits == 3) {
            s.player().approval = clamp(s.player().approval + 6, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            addNews(s, "🏹 LEGENDARY! 3/3 apples split — folklore in the making!");
        } else if (hits >= 1) {
            s.player().approval = clamp(s.player().approval + hits, 0, 100);
            addNews(s, "🏹 Apple shoot: " + hits + "/3 hits.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🏹 Missed every apple — assistant hospitalized!");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHeliTour(GameState s, int crowdScore) {
        if (s.month - s.lastHeliTourMonth < 3) return ActionResult.fail(s, "Heli tour cooldown 3 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Heli tour costs $1M.");
        s.lastHeliTourMonth = s.month;
        s.player().treasury -= cost;
        s.player().approval = clamp(s.player().approval + crowdScore, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + crowdScore / 2, 0, 100);
        addNews(s, "🚁 Whirlwind tour wraps — crowd score " + crowdScore + "/10.");
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWineTasting(GameState s, int correct) {
        if (s.month - s.lastWineTastingMonth < 2) return ActionResult.fail(s, "Wine tasting cooldown 2 months.");
        s.lastWineTastingMonth = s.month;
        if (correct == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🍷 Perfect palate! Sommeliers awed.");
        } else if (correct >= 1) {
            s.reputationIndex = clamp(s.reputationIndex + correct, 0, 100);
            addNews(s, "🍷 Wine tasting: " + correct + "/3 right.");
        } else {
            s.reputationIndex = Math.max(0, s.reputationIndex - 2);
            addNews(s, "🍷 Confused every glass — sommeliers laugh.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFalconry(GameState s, boolean perfectSequence) {
        if (s.month - s.lastFalconryMonth < 3) return ActionResult.fail(s, "Falconry cooldown 3 months.");
        s.lastFalconryMonth = s.month;
        if (perfectSequence) {
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🦅 Falconry show: perfect routine — visiting dignitaries gasp.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 1);
            addNews(s, "🦅 Falcon refuses the routine — awkward applause.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMasquerade(GameState s, int charm) {
        if (s.month - s.lastMasqueradeMonth < 4) return ActionResult.fail(s, "Masquerade cooldown 4 months.");
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Masquerade costs $2.5M.");
        s.lastMasqueradeMonth = s.month;
        s.player().treasury -= cost;
        s.masqueradeBalls++;
        if (charm >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 5, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎭 Masquerade was the talk of the season! (" + charm + "/10)");
        } else if (charm >= 5) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🎭 Masquerade went smoothly (" + charm + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🎭 Masquerade flopped (" + charm + "/10) — costly embarrassment.");
        }
        return ActionResult.ok(s);
    }

    // Round 80 — interactive minigames

    public static ActionResult resolveGrandPrix(GameState s, int perfectCorners) {
        if (s.month - s.lastGrandPrixMonth < 3) return ActionResult.fail(s, "Grand Prix cooldown 3 months.");
        s.lastGrandPrixMonth = s.month;
        if (perfectCorners >= 4) {
            s.grandPrixPodiums++;
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            addNews(s, "🏎️ Grand Prix VICTORY! Flawless laps — checkered flag waves.");
        } else if (perfectCorners >= 2) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🏎️ Grand Prix: " + perfectCorners + "/4 clean corners. Middle of pack.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🏎️ Grand Prix: crashed out (" + perfectCorners + "/4).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRoyalHunt(GameState s, boolean caught) {
        if (s.month - s.lastRoyalHuntMonth < 4) return ActionResult.fail(s, "Hunt cooldown 4 months.");
        s.lastRoyalHuntMonth = s.month;
        if (caught) {
            s.huntTrophies++;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🦁 The hunt succeeds! Trophy added to the gallery.");
        } else {
            s.fisheryHealth = clamp(s.fisheryHealth + 1, 0, 100); // beast escaped — nature wins
            s.player().approval = Math.max(0, s.player().approval - 1);
            addNews(s, "🦁 Beast escaped into the wild. Conservationists cheer.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCourtTrial(GameState s, int correctVerdicts) {
        if (s.month - s.lastCourtTrialMonth < 2) return ActionResult.fail(s, "Trial docket cooldown 2 months.");
        s.lastCourtTrialMonth = s.month;
        int swing = (correctVerdicts - 1) * 3; // 0:-3, 1:0, 2:3, 3:6
        s.judiciaryIndependence = clamp(s.judiciaryIndependence + swing, 0, 100);
        s.electoralIntegrity = clamp(s.electoralIntegrity + swing / 2, 0, 100);
        if (correctVerdicts == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "⚖️ All three verdicts hailed as fair. Public confidence soars.");
        } else if (correctVerdicts == 0) {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "⚖️ Every verdict overturned by appeal. Public uproar.");
        } else {
            addNews(s, "⚖️ Court session: " + correctVerdicts + "/3 verdicts upheld.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAnthemMemory(GameState s, boolean perfect) {
        if (s.month - s.lastAnthemMemoryMonth < 2) return ActionResult.fail(s, "Anthem rehearsal cooldown 2 months.");
        s.lastAnthemMemoryMonth = s.month;
        if (perfect) {
            s.nationalPride = clamp(s.nationalPride + 5, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎺 Anthem recital — flawless. National pride swells.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🎺 Wrong note in the anthem — viral cringe.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTournament(GameState s, int roundsWon) {
        if (s.month - s.lastTournamentMonth < 3) return ActionResult.fail(s, "Tournament cooldown 3 months.");
        s.lastTournamentMonth = s.month;
        if (roundsWon >= 2) {
            s.tournamentTitles++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🥋 Royal Tournament: WON " + roundsWon + "/3 rounds — champion!");
        } else if (roundsWon == 1) {
            addNews(s, "🥋 Tournament: 1/3 — honor preserved.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🥋 Tournament: defeated in all rounds.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStargazing(GameState s, int harmony) {
        if (s.month - s.lastStargazingMonth < 4) return ActionResult.fail(s, "Stargazing charter cooldown 4 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Stargazing costs $1.2M.");
        s.lastStargazingMonth = s.month;
        s.player().treasury -= cost;
        if (harmony >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🌌 The new royal banner is mesmerizing! Designers across the world copy it.");
        } else if (harmony >= 5) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🌌 New banner is adequate (" + harmony + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🌌 Banner is a clutter of stars — heraldry experts wince.");
        }
        return ActionResult.ok(s);
    }

    // Round 81 — interactive minigames

    public static ActionResult resolveRocketLaunch(GameState s, boolean success) {
        if (s.month - s.lastRocketLaunchMonth < 4) return ActionResult.fail(s, "Rocket pad cooldown 4 months.");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Launch costs $4M.");
        s.lastRocketLaunchMonth = s.month;
        s.player().treasury -= cost;
        if (success) {
            s.rocketsLaunched++;
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
            s.satelliteCount++;
            s.nationalPride = clamp(s.nationalPride + 5, 0, 100);
            addNews(s, "🚀 LIFTOFF! Successful launch — satellite in orbit.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🚀 Launch scrubbed in the wrong order — costly delay.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStateDinner(GameState s, int criticScore) {
        if (s.month - s.lastStateDinnerMonth < 2) return ActionResult.fail(s, "State dinner cooldown 2 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "State dinner costs $0.8M.");
        s.lastStateDinnerMonth = s.month;
        s.player().treasury -= cost;
        if (criticScore >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🍕 State dinner: Michelin-grade reviews! (" + criticScore + "/10)");
        } else if (criticScore >= 5) {
            s.reputationIndex = clamp(s.reputationIndex + 1, 0, 100);
            addNews(s, "🍕 State dinner: pleasant (" + criticScore + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🍕 State dinner: critics scathing (" + criticScore + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCastleSiege(GameState s, int defenseScore) {
        if (s.month - s.lastCastleSiegeMonth < 4) return ActionResult.fail(s, "Castle exercise cooldown 4 months.");
        s.lastCastleSiegeMonth = s.month;
        if (defenseScore >= 7) {
            s.player().military = clamp(s.player().military + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🏰 Castle exercise: walls held! Military readiness up.");
        } else if (defenseScore >= 4) {
            addNews(s, "🏰 Castle exercise: held the keep (" + defenseScore + "/10).");
        } else {
            s.player().military = Math.max(0, s.player().military - 2);
            addNews(s, "🏰 Castle fell to mock attackers — embarrassing drill.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveKiteFestival(GameState s, int matchScore) {
        if (s.month - s.lastKiteFestivalMonth < 2) return ActionResult.fail(s, "Kite festival cooldown 2 months.");
        s.lastKiteFestivalMonth = s.month;
        s.player().approval = clamp(s.player().approval + matchScore, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + matchScore / 2, 0, 100);
        if (matchScore >= 8) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪁 Kite festival fills the sky — postcard moment!");
        } else if (matchScore >= 4) {
            addNews(s, "🪁 Kite festival: decent turnout (" + matchScore + "/10).");
        } else {
            addNews(s, "🪁 Wind crushed the kites (" + matchScore + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDragonEgg(GameState s, boolean hatched) {
        if (s.month - s.lastDragonEggMonth < 6) return ActionResult.fail(s, "Dragon egg cooldown 6 months.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Egg incubation costs $3M.");
        s.lastDragonEggMonth = s.month;
        s.player().treasury -= cost;
        if (hatched) {
            s.dragonsHatched++;
            s.nationalPride = clamp(s.nationalPride + 6, 0, 100);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 5, 0, 100);
            addNews(s, "🐉 A dragon hatchling! The kingdom is in awe.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🐉 Egg failed to hatch — alchemists blamed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVolcanoCrisis(GameState s, int wisdom) {
        if (s.month - s.lastVolcanoCrisisMonth < 5) return ActionResult.fail(s, "Volcano drill cooldown 5 months.");
        s.lastVolcanoCrisisMonth = s.month;
        if (wisdom >= 3) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🌋 Volcano crisis: perfect response. Lives saved.");
        } else if (wisdom >= 2) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌋 Volcano crisis handled — minor losses.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 6);
            s.player().treasury -= 5_000_000L;
            addNews(s, "🌋 Volcano crisis mishandled. Heavy losses (-$5M).");
        }
        return ActionResult.ok(s);
    }

    // Round 82 — interactive minigames

    public static ActionResult resolveNavalReview(GameState s, int score) {
        if (s.month - s.lastNavalReviewMonth < 4) return ActionResult.fail(s, "Naval review cooldown 4 months.");
        s.lastNavalReviewMonth = s.month;
        if (score >= 8) {
            s.player().military = clamp(s.player().military + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🚢 Naval review: thunderous applause from foreign attachés!");
        } else if (score >= 5) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🚢 Naval review: workmanlike display (" + score + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🚢 Naval review fumbled (" + score + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePantomime(GameState s, int correct) {
        if (s.month - s.lastPantomimeMonth < 2) return ActionResult.fail(s, "Pantomime cooldown 2 months.");
        s.lastPantomimeMonth = s.month;
        s.player().approval = clamp(s.player().approval + (correct - 2), 0, 100);
        if (correct == 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎭 Pantomime perfection — 4/4 guessed!");
        } else if (correct >= 2) {
            addNews(s, "🎭 Pantomime: " + correct + "/4 guessed.");
        } else {
            addNews(s, "🎭 Pantomime baffled the court (" + correct + "/4).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTeaCeremony(GameState s, boolean perfect) {
        if (s.month - s.lastTeaCeremonyMonth < 3) return ActionResult.fail(s, "Tea ceremony cooldown 3 months.");
        s.lastTeaCeremonyMonth = s.month;
        if (perfect) {
            s.reputationIndex = clamp(s.reputationIndex + 5, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🍵 Flawless tea ceremony — visiting delegation bows deeply.");
        } else {
            s.reputationIndex = Math.max(0, s.reputationIndex - 2);
            addNews(s, "🍵 Tea ceremony missteps noted by the delegation.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGardenDesign(GameState s, int harmony) {
        if (s.month - s.lastGardenDesignMonth < 3) return ActionResult.fail(s, "Garden design cooldown 3 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Garden costs $0.8M.");
        s.lastGardenDesignMonth = s.month;
        s.player().treasury -= cost;
        s.gardensDesigned++;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
        if (harmony >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🌹 Royal Gardens dazzle — visitors line up.");
        } else if (harmony >= 5) {
            addNews(s, "🌹 Garden serene (" + harmony + "/10).");
        } else {
            addNews(s, "🌹 Garden wilts in mismatch (" + harmony + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveZooExhibit(GameState s, int draw) {
        if (s.month - s.lastZooExhibitMonth < 4) return ActionResult.fail(s, "Zoo exhibit cooldown 4 months.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Zoo exhibit costs $2M.");
        s.lastZooExhibitMonth = s.month;
        s.player().treasury -= cost;
        s.zooExhibits++;
        long revenue = draw * 600_000L;
        s.player().treasury += revenue;
        s.tourismLevel = clamp(s.tourismLevel + draw / 2, 0, 100);
        s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
        s.player().approval = clamp(s.player().approval + draw / 3, 0, 100);
        addNews(s, "🦒 Zoo exhibit opens — visitor draw " + draw + "/10 ($" + (revenue / 1_000_000) + "M).");
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMagicShow(GameState s, int wow) {
        if (s.month - s.lastMagicShowMonth < 2) return ActionResult.fail(s, "Magic show cooldown 2 months.");
        s.lastMagicShowMonth = s.month;
        s.player().approval = clamp(s.player().approval + wow / 2, 0, 100);
        if (wow >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🎩 Royal Magic Show astonishes — viral wonder!");
        } else if (wow >= 4) {
            addNews(s, "🎩 Magic show entertains (" + wow + "/10).");
        } else {
            addNews(s, "🎩 Tricks fall flat (" + wow + "/10).");
        }
        return ActionResult.ok(s);
    }

    // Round 83 — interactive minigames

    public static ActionResult resolveIceCream(GameState s, int rating) {
        if (s.month - s.lastIceCreamMonth < 2) return ActionResult.fail(s, "Ice cream cart cooldown 2 months.");
        s.lastIceCreamMonth = s.month;
        s.player().approval = clamp(s.player().approval + rating / 2, 0, 100);
        if (rating >= 8) {
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🍦 Royal Cart goes viral! Lines around the block.");
        } else if (rating >= 4) {
            addNews(s, "🍦 Ice cream cart: tasty turnout (" + rating + "/10).");
        } else {
            addNews(s, "🍦 Flavor mismatch — children walk away.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBobsled(GameState s, int cleanTurns) {
        if (s.month - s.lastBobsledMonth < 3) return ActionResult.fail(s, "Bobsled cooldown 3 months.");
        s.lastBobsledMonth = s.month;
        if (cleanTurns >= 4) {
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🎢 Bobsled gold! Perfect lines all the way down.");
        } else if (cleanTurns >= 2) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎢 Bobsled: " + cleanTurns + "/4 clean turns.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🎢 Bobsled crash on national TV.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCaravan(GameState s, int profitTier) {
        if (s.month - s.lastCaravanMonth < 3) return ActionResult.fail(s, "Caravan cooldown 3 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Caravan stake costs $1M.");
        s.lastCaravanMonth = s.month;
        s.player().treasury -= cost;
        long revenue = profitTier * 800_000L;
        s.player().treasury += revenue;
        s.caravanProfit += profitTier;
        if (profitTier >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🐪 Caravan returns laden — $" + (revenue / 1_000_000) + "M profit!");
        } else if (profitTier >= 3) {
            addNews(s, "🐪 Caravan returns — modest haul ($" + (revenue / 1_000_000) + "M).");
        } else {
            addNews(s, "🐪 Caravan looted on the road.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSwimMeet(GameState s, int medals) {
        if (s.month - s.lastSwimMeetMonth < 2) return ActionResult.fail(s, "Swim meet cooldown 2 months.");
        s.lastSwimMeetMonth = s.month;
        s.player().approval = clamp(s.player().approval + medals, 0, 100);
        if (medals >= 3) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🏊 Royal Swim Meet: " + medals + "/4 medals — anthem plays!");
        } else if (medals >= 1) {
            addNews(s, "🏊 Swim meet: " + medals + "/4 medals.");
        } else {
            addNews(s, "🏊 Swim meet: no medals.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSummitClimb(GameState s, boolean summited) {
        if (s.month - s.lastSummitClimbMonth < 5) return ActionResult.fail(s, "Climb cooldown 5 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Expedition costs $1.5M.");
        s.lastSummitClimbMonth = s.month;
        s.player().treasury -= cost;
        if (summited) {
            s.summitsClimbed++;
            s.nationalPride = clamp(s.nationalPride + 6, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🧗 SUMMIT REACHED! Flag planted at the peak.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🧗 Climb aborted — frostbite & headlines.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHoneyHarvest(GameState s, int perfectSteps) {
        if (s.month - s.lastHoneyHarvestMonth < 2) return ActionResult.fail(s, "Apiary cooldown 2 months.");
        s.lastHoneyHarvestMonth = s.month;
        long revenue = perfectSteps * 300_000L;
        s.player().treasury += revenue;
        s.biodiversityIndex = clamp(s.biodiversityIndex + perfectSteps / 2, 0, 100);
        if (perfectSteps >= 4) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐝 Honey harvest perfect — apiary thrives ($" + (revenue / 1000) + "K).");
        } else if (perfectSteps >= 2) {
            addNews(s, "🐝 Honey harvest: " + perfectSteps + "/4 steps right ($" + (revenue / 1000) + "K).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 1);
            addNews(s, "🐝 Bees angry — botched harvest.");
        }
        return ActionResult.ok(s);
    }

    // Round 84 — interactive minigames

    public static ActionResult resolveOrchestra(GameState s, int harmony) {
        if (s.month - s.lastOrchestraMonth < 2) return ActionResult.fail(s, "Orchestra cooldown 2 months.");
        long cost = 600_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Concert costs $0.6M.");
        s.lastOrchestraMonth = s.month;
        s.player().treasury -= cost;
        s.orchestraConcerts++;
        if (harmony >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🎻 Orchestra concert: standing ovation! (" + harmony + "/10)");
        } else if (harmony >= 5) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🎻 Pleasant concert (" + harmony + "/10).");
        } else {
            addNews(s, "🎻 Discordant — patrons walk out (" + harmony + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHighSpeedLine(GameState s, int ridership) {
        if (s.month - s.lastHighSpeedLineMonth < 5) return ActionResult.fail(s, "High-speed planning cooldown 5 months.");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Line build costs $5M.");
        s.lastHighSpeedLineMonth = s.month;
        s.player().treasury -= cost;
        s.railNetworkLevel = Math.min(3, s.railNetworkLevel + 1);
        long revenue = ridership * 800_000L;
        s.player().treasury += revenue;
        if (ridership >= 8) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🚆 New line is a hit — ridership " + ridership + "/10 ($" + (revenue / 1_000_000) + "M).");
        } else if (ridership >= 4) {
            addNews(s, "🚆 New line opens (" + ridership + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🚆 Empty trains — ridership only " + ridership + "/10.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoinMint(GameState s, int beauty) {
        if (s.month - s.lastCoinMintMonth < 4) return ActionResult.fail(s, "Mint cooldown 4 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Minting costs $1.5M.");
        s.lastCoinMintMonth = s.month;
        s.player().treasury -= cost;
        s.coinsMinted++;
        if (beauty >= 8) {
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.currencyStrength = clamp(s.currencyStrength + 3, 0, 100);
            addNews(s, "🪙 New coronation coin is gorgeous — collectors swarm.");
        } else if (beauty >= 5) {
            s.currencyStrength = clamp(s.currencyStrength + 1, 0, 100);
            addNews(s, "🪙 Coronation coin minted (" + beauty + "/10).");
        } else {
            addNews(s, "🪙 Ugly coin — recalled within weeks.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveArcade(GameState s, int wins) {
        if (s.month - s.lastArcadeMonth < 2) return ActionResult.fail(s, "Arcade cooldown 2 months.");
        s.lastArcadeMonth = s.month;
        if (wins >= 2) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🎮 Royal Arcade Tournament: " + wins + "/3 rounds won. Gamers cheer!");
        } else if (wins == 1) {
            addNews(s, "🎮 Arcade: 1/3 won.");
        } else {
            addNews(s, "🎮 Swept 0/3 at the arcade.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFilibuster(GameState s, boolean perfect) {
        if (s.month - s.lastFilibusterMonth < 3) return ActionResult.fail(s, "Filibuster cooldown 3 months.");
        s.lastFilibusterMonth = s.month;
        if (perfect) {
            s.electoralIntegrity = clamp(s.electoralIntegrity + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🏛️ Filibuster held — flawless speech rotation.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🏛️ Filibuster lost the floor — opposition pounces.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBazaar(GameState s, int wins) {
        if (s.month - s.lastBazaarMonth < 2) return ActionResult.fail(s, "Bazaar cooldown 2 months.");
        s.lastBazaarMonth = s.month;
        long save = wins * 500_000L;
        s.player().treasury += save;
        if (wins == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🛒 Master haggler! Saved $" + (save / 1000) + "K.");
        } else if (wins >= 1) {
            addNews(s, "🛒 Bazaar haggle: " + wins + "/3 wins ($" + (save / 1000) + "K saved).");
        } else {
            addNews(s, "🛒 Merchants out-haggled you (0/3).");
        }
        return ActionResult.ok(s);
    }

    // Round 85 — interactive minigames

    public static ActionResult resolveAirshow(GameState s, int perfect) {
        if (s.month - s.lastAirshowMonth < 3) return ActionResult.fail(s, "Airshow cooldown 3 months.");
        s.lastAirshowMonth = s.month;
        if (perfect >= 4) {
            s.nationalPride = clamp(s.nationalPride + 5, 0, 100);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🛬 Airshow stuns! Flawless aerobatics.");
        } else if (perfect >= 2) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛬 Airshow: " + perfect + "/4 clean stunts.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🛬 Airshow crash — emergency landing.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMural(GameState s, int harmony) {
        if (s.month - s.lastMuralMonth < 2) return ActionResult.fail(s, "Mural cooldown 2 months.");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Mural costs $0.5M.");
        s.lastMuralMonth = s.month;
        s.player().treasury -= cost;
        s.muralsPainted++;
        s.player().approval = clamp(s.player().approval + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🎨 Civic mural is a masterpiece — photographed worldwide.");
        } else if (harmony >= 5) {
            addNews(s, "🎨 Civic mural pleases the neighborhood (" + harmony + "/10).");
        } else {
            addNews(s, "🎨 Mural derided as ugly (" + harmony + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBakery(GameState s, boolean perfect) {
        if (s.month - s.lastBakeryMonth < 2) return ActionResult.fail(s, "Bakery cooldown 2 months.");
        s.lastBakeryMonth = s.month;
        if (perfect) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🍞 Royal Bakery: golden loaves — crowds queue at dawn.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🍞 Bakery missteps — bread burnt on national TV.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePilgrimage(GameState s, int correctPaths) {
        if (s.month - s.lastPilgrimageMonth < 4) return ActionResult.fail(s, "Pilgrimage cooldown 4 months.");
        s.lastPilgrimageMonth = s.month;
        if (correctPaths >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 5, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🛕 Pilgrimage flawless — the faithful are inspired.");
        } else if (correctPaths >= 2) {
            s.religiousHarmony = clamp(s.religiousHarmony + 1, 0, 100);
            addNews(s, "🛕 Pilgrimage completed (" + correctPaths + "/4).");
        } else {
            s.religiousHarmony = Math.max(0, s.religiousHarmony - 2);
            addNews(s, "🛕 Pilgrimage lost in wilderness.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveArchaeology(GameState s, int richness) {
        if (s.month - s.lastArchaeologyMonth < 3) return ActionResult.fail(s, "Dig cooldown 3 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Dig costs $1.2M.");
        s.lastArchaeologyMonth = s.month;
        s.player().treasury -= cost;
        s.archaeoFinds++;
        if (richness >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            addNews(s, "🦴 Archaeology jackpot! Historic find unveiled.");
        } else if (richness >= 4) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🦴 Dig yields modest finds (" + richness + "/10).");
        } else {
            addNews(s, "🦴 Dig comes up dry.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePinball(GameState s, int multiplier) {
        if (s.month - s.lastPinballMonth < 2) return ActionResult.fail(s, "Pinball cooldown 2 months.");
        s.lastPinballMonth = s.month;
        s.player().treasury += multiplier * 200_000L;
        s.player().approval = clamp(s.player().approval + multiplier / 2, 0, 100);
        if (multiplier >= 8) {
            addNews(s, "🎰 PINBALL WIZARD! Score x" + multiplier);
        } else if (multiplier >= 4) {
            addNews(s, "🎰 Pinball: solid x" + multiplier + " run.");
        } else {
            addNews(s, "🎰 Pinball: drained the ball early (x" + multiplier + ").");
        }
        return ActionResult.ok(s);
    }

    // Round 86 — interactive minigames

    public static ActionResult resolveChiliCookoff(GameState s, int rating) {
        if (s.month - s.lastChiliCookoffMonth < 2) return ActionResult.fail(s, "Cook-off cooldown 2 months.");
        s.lastChiliCookoffMonth = s.month;
        s.player().approval = clamp(s.player().approval + rating / 2, 0, 100);
        if (rating >= 8) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🌶 Chili cook-off: 1st place! Recipe goes viral.");
        } else if (rating >= 4) {
            addNews(s, "🌶 Chili: jury approves (" + rating + "/10).");
        } else {
            addNews(s, "🌶 Chili: jury spits it out (" + rating + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDroneDisplay(GameState s, int wow) {
        if (s.month - s.lastDroneDisplayMonth < 3) return ActionResult.fail(s, "Drone display cooldown 3 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Display costs $1.5M.");
        s.lastDroneDisplayMonth = s.month;
        s.player().treasury -= cost;
        if (wow >= 8) {
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🪁 Drone show breathtaking! Sky lights up.");
        } else if (wow >= 5) {
            addNews(s, "🪁 Drone show watchable (" + wow + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🪁 Drone collisions — fiery debacle.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRoast(GameState s, int hits) {
        if (s.month - s.lastRoastMonth < 2) return ActionResult.fail(s, "Roast cooldown 2 months.");
        s.lastRoastMonth = s.month;
        s.player().approval = clamp(s.player().approval + (hits - 1) * 2, 0, 100);
        if (hits == 3) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎤 Stand-up: killed it 3/3 — booked on late-night.");
        } else if (hits >= 1) {
            addNews(s, "🎤 Stand-up: " + hits + "/3 landed.");
        } else {
            addNews(s, "🎤 Stand-up: bombed in front of the press.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTourDeNation(GameState s, int podiumScore) {
        if (s.month - s.lastTourDeNationMonth < 3) return ActionResult.fail(s, "Tour de Nation cooldown 3 months.");
        s.lastTourDeNationMonth = s.month;
        if (podiumScore >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🚲 Tour de Nation: yellow jersey! " + podiumScore + "/4 stages won.");
        } else if (podiumScore >= 2) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚲 Tour de Nation: " + podiumScore + "/4 stages.");
        } else {
            addNews(s, "🚲 Tour de Nation: pulled out — exhaustion.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAuction(GameState s, int wins, long spent) {
        if (s.month - s.lastAuctionMonth < 3) return ActionResult.fail(s, "Auction cooldown 3 months.");
        if (s.player().treasury < spent) return ActionResult.fail(s, "Treasury can't cover bids.");
        s.lastAuctionMonth = s.month;
        s.player().treasury -= spent;
        s.auctionsWon += wins;
        if (wins == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪧 Auction sweep! Won all 3 lots ($" + (spent / 1_000_000) + "M).");
        } else if (wins >= 1) {
            addNews(s, "🪧 Auction: won " + wins + "/3 lots.");
        } else {
            addNews(s, "🪧 Auction: outbid on every lot.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSpaTreatment(GameState s, int harmony) {
        if (s.month - s.lastSpaTreatmentMonth < 2) return ActionResult.fail(s, "Spa cooldown 2 months.");
        long cost = 400_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Spa visit costs $0.4M.");
        s.lastSpaTreatmentMonth = s.month;
        s.player().treasury -= cost;
        s.spaVisits++;
        s.lifestyleHealth = clamp(s.lifestyleHealth + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🛀 Spa day: rejuvenated — press shots glow.");
        } else if (harmony >= 4) {
            addNews(s, "🛀 Spa day: pleasant.");
        } else {
            addNews(s, "🛀 Spa day: treatments clashed — bad mood.");
        }
        return ActionResult.ok(s);
    }

    // Round 87 — interactive minigames

    public static ActionResult resolveBlacksmith(GameState s, int perfect) {
        if (s.month - s.lastBlacksmithMonth < 3) return ActionResult.fail(s, "Forge cooldown 3 months.");
        s.lastBlacksmithMonth = s.month;
        if (perfect >= 4) {
            s.blacksmithMasterworks++;
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.industrialIndex = clamp(s.industrialIndex + 3, 0, 100);
            addNews(s, "⚒ Forge masterwork! Smiths apprentice in droves.");
        } else if (perfect >= 2) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "⚒ Forge: " + perfect + "/4 clean strikes.");
        } else {
            addNews(s, "⚒ Forge bungled — blade snapped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTrainHeist(GameState s, int defeated) {
        if (s.month - s.lastTrainHeistMonth < 3) return ActionResult.fail(s, "Train heist cooldown 3 months.");
        s.lastTrainHeistMonth = s.month;
        s.player().treasury += defeated * 800_000L; // bandit gold seized
        if (defeated >= 3) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.crimeRate = Math.max(0, s.crimeRate - 5);
            addNews(s, "🚂 All 3 raids foiled! Bandits in chains.");
        } else if (defeated >= 1) {
            addNews(s, "🚂 Train raid: " + defeated + "/3 stopped.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🚂 Bandits loot the royal cars.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveButterfly(GameState s, int wings) {
        if (s.month - s.lastButterflyMonth < 3) return ActionResult.fail(s, "Butterfly conservatory cooldown 3 months.");
        long cost = 700_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Conservatory costs $0.7M.");
        s.lastButterflyMonth = s.month;
        s.player().treasury -= cost;
        s.biodiversityIndex = clamp(s.biodiversityIndex + wings, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + wings / 2, 0, 100);
        if (wings >= 8) {
            addNews(s, "🦋 Conservatory teems with wings — magical sight!");
        } else if (wings >= 4) {
            addNews(s, "🦋 Butterflies arrive (" + wings + "/10).");
        } else {
            addNews(s, "🦋 Conservatory underwhelms (" + wings + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTreasureHunt(GameState s, int chests) {
        if (s.month - s.lastTreasureHuntMonth < 4) return ActionResult.fail(s, "Treasure hunt cooldown 4 months.");
        s.lastTreasureHuntMonth = s.month;
        s.treasureChestsFound += chests;
        s.player().treasury += chests * 1_200_000L;
        if (chests >= 4) {
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            addNews(s, "🏝 Treasure hunt: ALL 4 chests! Pirate map paid off.");
        } else if (chests >= 1) {
            addNews(s, "🏝 Treasure hunt: " + chests + "/4 chests ($" + (chests * 1200) + "K).");
        } else {
            addNews(s, "🏝 Treasure hunt: empty handed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMirrorMaze(GameState s, boolean escaped) {
        if (s.month - s.lastMirrorMazeMonth < 3) return ActionResult.fail(s, "Mirror maze cooldown 3 months.");
        s.lastMirrorMazeMonth = s.month;
        if (escaped) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🪞 Mirror maze: escaped on first try! Crowd cheers.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 1);
            addNews(s, "🪞 Mirror maze: lost — guards had to rescue.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDisasterConvoy(GameState s, int correct) {
        if (s.month - s.lastDisasterConvoyMonth < 4) return ActionResult.fail(s, "Disaster drill cooldown 4 months.");
        s.lastDisasterConvoyMonth = s.month;
        if (correct == 3) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🛻 Disaster relief: textbook execution.");
        } else if (correct == 2) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛻 Disaster relief: " + correct + "/3 right calls.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🛻 Disaster relief botched — bad press.");
        }
        return ActionResult.ok(s);
    }

    // Round 88 — interactive minigames

    public static ActionResult resolveObservatory(GameState s, int discoveryScore) {
        if (s.month - s.lastObservatoryMonth < 3) return ActionResult.fail(s, "Observatory cooldown 3 months.");
        long cost = 900_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Observatory night costs $0.9M.");
        s.lastObservatoryMonth = s.month;
        s.player().treasury -= cost;
        if (discoveryScore >= 8) {
            s.observatoryDiscoveries++;
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
            addNews(s, "🪐 Observatory: new astronomical discovery announced!");
        } else if (discoveryScore >= 4) {
            addNews(s, "🪐 Observatory night: useful data (" + discoveryScore + "/10).");
        } else {
            addNews(s, "🪐 Observatory: cloudy skies wasted.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTapestry(GameState s, boolean perfect) {
        if (s.month - s.lastTapestryMonth < 3) return ActionResult.fail(s, "Tapestry cooldown 3 months.");
        s.lastTapestryMonth = s.month;
        if (perfect) {
            s.tapestriesWoven++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪡 Royal Tapestry: a masterpiece for the great hall.");
        } else {
            addNews(s, "🪡 Tapestry tangled — half-finished, hung anyway.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePottery(GameState s, int perfect) {
        if (s.month - s.lastPotteryMonth < 2) return ActionResult.fail(s, "Pottery cooldown 2 months.");
        s.lastPotteryMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect, 0, 100);
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎨 Pottery: heirloom-grade vessel emerges!");
        } else if (perfect >= 2) {
            addNews(s, "🎨 Pottery: " + perfect + "/4 steps right.");
        } else {
            addNews(s, "🎨 Pottery: clay collapses on the wheel.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePenPal(GameState s, int correctTones) {
        if (s.month - s.lastPenPalMonth < 2) return ActionResult.fail(s, "Pen-pal cooldown 2 months.");
        s.lastPenPalMonth = s.month;
        if (correctTones == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 4, 0, 100);
            addNews(s, "🪶 Pen-pal diplomacy: every letter struck the right chord.");
        } else if (correctTones >= 1) {
            s.reputationIndex = clamp(s.reputationIndex + correctTones, 0, 100);
            addNews(s, "🪶 Letters sent: " + correctTones + "/3 well-received.");
        } else {
            s.reputationIndex = Math.max(0, s.reputationIndex - 3);
            addNews(s, "🪶 Letters misread by all three recipients.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMarchingBand(GameState s, int score) {
        if (s.month - s.lastMarchingBandMonth < 2) return ActionResult.fail(s, "Marching band cooldown 2 months.");
        s.lastMarchingBandMonth = s.month;
        s.nationalPride = clamp(s.nationalPride + score / 2, 0, 100);
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎺 Marching band thunderous — viral parade clip!");
        } else if (score >= 4) {
            addNews(s, "🎺 Marching band: lively (" + score + "/10).");
        } else {
            addNews(s, "🎺 Marching band: out of step (" + score + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHarvestFestival(GameState s, int bounty) {
        if (s.month - s.lastHarvestFestivalMonth < 3) return ActionResult.fail(s, "Harvest festival cooldown 3 months.");
        s.lastHarvestFestivalMonth = s.month;
        long revenue = bounty * 500_000L;
        s.player().treasury += revenue;
        s.tourismLevel = clamp(s.tourismLevel + bounty / 2, 0, 100);
        if (bounty >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🌾 Harvest festival packs the fairgrounds ($" + (revenue / 1_000_000) + "M).");
        } else if (bounty >= 4) {
            addNews(s, "🌾 Harvest festival: cheerful (" + bounty + "/10).");
        } else {
            addNews(s, "🌾 Harvest festival rained out (" + bounty + "/10).");
        }
        return ActionResult.ok(s);
    }

    // Round 89 — interactive minigames

    public static ActionResult resolveDemolition(GameState s, int crashes) {
        if (s.month - s.lastDemolitionMonth < 3) return ActionResult.fail(s, "Demolition derby cooldown 3 months.");
        s.lastDemolitionMonth = s.month;
        if (crashes >= 4) {
            s.demolitionVictories++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🏎 Demolition Derby champion! Last car standing.");
        } else if (crashes >= 2) {
            addNews(s, "🏎 Demolition Derby: " + crashes + "/4 hits landed.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🏎 Demolition Derby: out early.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCurling(GameState s, int inHouse) {
        if (s.month - s.lastCurlingMonth < 2) return ActionResult.fail(s, "Curling cooldown 2 months.");
        s.lastCurlingMonth = s.month;
        if (inHouse >= 4) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🪨 Curling: 4/4 in the house — gold medal!");
        } else if (inHouse >= 2) {
            addNews(s, "🪨 Curling: " + inHouse + "/4 stones in.");
        } else {
            addNews(s, "🪨 Curling: most stones rolled out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRollerDisco(GameState s, int hype) {
        if (s.month - s.lastRollerDiscoMonth < 2) return ActionResult.fail(s, "Roller disco cooldown 2 months.");
        s.lastRollerDiscoMonth = s.month;
        s.player().approval = clamp(s.player().approval + hype / 2, 0, 100);
        if (hype >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🛼 Roller disco: floor is on fire — viral moves!");
        } else if (hype >= 4) {
            addNews(s, "🛼 Roller disco: fun set (" + hype + "/10).");
        } else {
            addNews(s, "🛼 Roller disco: fell hard.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveIndieFilm(GameState s, int juryScore) {
        if (s.month - s.lastIndieFilmMonth < 3) return ActionResult.fail(s, "Indie festival cooldown 3 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $1.5M.");
        s.lastIndieFilmMonth = s.month;
        s.player().treasury -= cost;
        s.indieFilmPremieres++;
        if (juryScore >= 8) {
            s.filmIndustryLevel = Math.min(3, s.filmIndustryLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🎬 Indie Festival: top jury prize awarded!");
        } else if (juryScore >= 5) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎬 Festival decent (" + juryScore + "/10).");
        } else {
            addNews(s, "🎬 Festival flops — critics savage the slate.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveScooterTour(GameState s, int correct) {
        if (s.month - s.lastScooterTourMonth < 2) return ActionResult.fail(s, "Scooter tour cooldown 2 months.");
        s.lastScooterTourMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + correct / 2, 0, 100);
        if (correct >= 4) {
            addNews(s, "🛵 Scooter tour: perfect route — followers explode.");
        } else if (correct >= 2) {
            addNews(s, "🛵 Scooter tour: " + correct + "/4 right.");
        } else {
            addNews(s, "🛵 Scooter tour: got lost on camera.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveYogaRetreat(GameState s, int perfect) {
        if (s.month - s.lastYogaRetreatMonth < 3) return ActionResult.fail(s, "Yoga retreat cooldown 3 months.");
        long cost = 400_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Yoga retreat costs $0.4M.");
        s.lastYogaRetreatMonth = s.month;
        s.player().treasury -= cost;
        s.lifestyleHealth = clamp(s.lifestyleHealth + perfect, 0, 100);
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🛕 Yoga retreat: blissful — nation chills.");
        } else if (perfect >= 2) {
            addNews(s, "🛕 Yoga retreat: " + perfect + "/4 poses nailed.");
        } else {
            addNews(s, "🛕 Yoga retreat: pulled a hamstring on stream.");
        }
        return ActionResult.ok(s);
    }

    // Round 90 — interactive minigames

    public static ActionResult resolveSubRescue(GameState s, boolean success) {
        if (s.month - s.lastSubRescueMonth < 4) return ActionResult.fail(s, "Sub rescue cooldown 4 months.");
        s.lastSubRescueMonth = s.month;
        if (success) {
            s.subRescues++;
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🚤 Sub crew rescued! Navy honored, families reunited.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🚤 Sub rescue bungled — tragic outcome.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVolleyball(GameState s, int points) {
        if (s.month - s.lastVolleyballMonth < 2) return ActionResult.fail(s, "Volleyball cooldown 2 months.");
        s.lastVolleyballMonth = s.month;
        if (points >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🏐 Volleyball: " + points + "/4 rallies won — champions!");
        } else if (points >= 2) {
            addNews(s, "🏐 Volleyball: " + points + "/4 rallies won.");
        } else {
            addNews(s, "🏐 Volleyball: swept off the court.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRobotics(GameState s, int score) {
        if (s.month - s.lastRoboticsMonth < 3) return ActionResult.fail(s, "Robotics cooldown 3 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Workshop costs $1M.");
        s.lastRoboticsMonth = s.month;
        s.player().treasury -= cost;
        if (score >= 8) {
            s.automationLevel = Math.min(3, s.automationLevel + 1);
            s.startupIndex = clamp(s.startupIndex + 3, 0, 100);
            addNews(s, "🪛 Robotics demo astonishes — venture capital pours in.");
        } else if (score >= 4) {
            s.startupIndex = clamp(s.startupIndex + 1, 0, 100);
            addNews(s, "🪛 Robotics demo decent (" + score + "/10).");
        } else {
            addNews(s, "🪛 Robot fell over on stage.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveScienceFair(GameState s, int score) {
        if (s.month - s.lastScienceFairMonth < 3) return ActionResult.fail(s, "Science fair cooldown 3 months.");
        s.lastScienceFairMonth = s.month;
        if (score >= 8) {
            s.universityCount = Math.min(5, s.universityCount + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🧪 Science fair inspires a generation!");
        } else if (score >= 4) {
            addNews(s, "🧪 Science fair: solid showing (" + score + "/10).");
        } else {
            addNews(s, "🧪 Science fair flat (" + score + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLumberjack(GameState s, int wins) {
        if (s.month - s.lastLumberjackMonth < 2) return ActionResult.fail(s, "Lumberjack cooldown 2 months.");
        s.lastLumberjackMonth = s.month;
        if (wins >= 4) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🪓 Lumberjack sports: all 4 events won — legend status!");
        } else if (wins >= 2) {
            addNews(s, "🪓 Lumberjack: " + wins + "/4 events.");
        } else {
            addNews(s, "🪓 Lumberjack: chips fall flat.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAsteroidMining(GameState s, int yield) {
        if (s.month - s.lastAsteroidMiningMonth < 5) return ActionResult.fail(s, "Asteroid op cooldown 5 months.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Mining mission costs $3M.");
        s.lastAsteroidMiningMonth = s.month;
        s.player().treasury -= cost;
        s.asteroidMiningRuns++;
        long revenue = yield * 1_500_000L;
        s.player().treasury += revenue;
        s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
        if (yield >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🪐 Asteroid haul! Bonanza yields $" + (revenue / 1_000_000) + "M.");
        } else if (yield >= 4) {
            addNews(s, "🪐 Asteroid mission: ore $" + (revenue / 1_000_000) + "M.");
        } else {
            addNews(s, "🪐 Asteroids barren ($" + (revenue / 1_000_000) + "M).");
        }
        return ActionResult.ok(s);
    }

    // Round 91 — interactive minigames

    public static ActionResult resolveVoiceAuditions(GameState s, int correct) {
        if (s.month - s.lastVoiceAuditionsMonth < 2) return ActionResult.fail(s, "Voice auditions cooldown 2 months.");
        s.lastVoiceAuditionsMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        if (correct >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎤 Voice auditions perfect — TV ratings soar.");
        } else if (correct >= 2) {
            addNews(s, "🎤 Voice auditions: " + correct + "/4 correct calls.");
        } else {
            addNews(s, "🎤 Wrong picks across the board — viewers groan.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChariotRace(GameState s, int podium) {
        if (s.month - s.lastChariotRaceMonth < 3) return ActionResult.fail(s, "Chariot race cooldown 3 months.");
        s.lastChariotRaceMonth = s.month;
        if (podium >= 4) {
            s.nationalPride = clamp(s.nationalPride + 4, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🐎 Chariot WIN — laurel wreath!");
        } else if (podium >= 2) {
            addNews(s, "🐎 Chariot: " + podium + "/4 clean turns.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🐎 Chariot crashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAquarium(GameState s, int chemistry) {
        if (s.month - s.lastAquariumMonth < 3) return ActionResult.fail(s, "Aquarium cooldown 3 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Aquarium exhibit costs $1.2M.");
        s.lastAquariumMonth = s.month;
        s.player().treasury -= cost;
        s.aquariumExhibits++;
        s.tourismLevel = clamp(s.tourismLevel + chemistry / 2, 0, 100);
        s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
        if (chemistry >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🐬 Aquarium: harmonious tank — instant landmark.");
        } else if (chemistry >= 4) {
            addNews(s, "🐬 Aquarium: pleasant (" + chemistry + "/10).");
        } else {
            addNews(s, "🐬 Aquarium: species fight — bad press.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTriviaNight(GameState s, int correct) {
        if (s.month - s.lastTriviaNightMonth < 2) return ActionResult.fail(s, "Trivia cooldown 2 months.");
        s.lastTriviaNightMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        s.reputationIndex = clamp(s.reputationIndex + correct / 2, 0, 100);
        if (correct == 4) {
            addNews(s, "🧠 Trivia perfect 4/4 — brainy president!");
        } else if (correct >= 2) {
            addNews(s, "🧠 Trivia: " + correct + "/4.");
        } else {
            addNews(s, "🧠 Trivia: embarrassing whiff (" + correct + "/4).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVineyardHarvest(GameState s, int perfect) {
        if (s.month - s.lastVineyardHarvestMonth < 3) return ActionResult.fail(s, "Vineyard cooldown 3 months.");
        s.lastVineyardHarvestMonth = s.month;
        long revenue = perfect * 600_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🍷 Vineyard: vintage of the decade ($" + (revenue / 1_000_000) + "M).");
        } else if (perfect >= 2) {
            addNews(s, "🍷 Vineyard: " + perfect + "/4 clusters perfectly timed.");
        } else {
            addNews(s, "🍷 Vineyard: overripe or sour — disappointing year.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSandMandala(GameState s, boolean perfect) {
        if (s.month - s.lastSandMandalaMonth < 3) return ActionResult.fail(s, "Mandala cooldown 3 months.");
        s.lastSandMandalaMonth = s.month;
        if (perfect) {
            s.mandalasComplete++;
            s.religiousHarmony = clamp(s.religiousHarmony + 4, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🏯 Sand mandala completed — meditative beauty captured on film.");
        } else {
            addNews(s, "🏯 Mandala sequence broken — abandoned half-done.");
        }
        return ActionResult.ok(s);
    }

    // Round 92 — interactive minigames

    public static ActionResult resolveCrabCatch(GameState s, int catches) {
        if (s.month - s.lastCrabCatchMonth < 2) return ActionResult.fail(s, "Crab catch cooldown 2 months.");
        s.lastCrabCatchMonth = s.month;
        long revenue = catches * 300_000L;
        s.player().treasury += revenue;
        s.fisheryHealth = Math.max(0, s.fisheryHealth - catches / 2);
        if (catches >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦀 Crab catch: all 4 traps full ($" + (revenue / 1000) + "K).");
        } else if (catches >= 1) {
            addNews(s, "🦀 Crab catch: " + catches + "/4 traps.");
        } else {
            addNews(s, "🦀 Crab catch: empty traps.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveIceSculpting(GameState s, int perfect) {
        if (s.month - s.lastIceSculptingMonth < 3) return ActionResult.fail(s, "Ice sculpting cooldown 3 months.");
        s.lastIceSculptingMonth = s.month;
        if (perfect >= 4) {
            s.iceSculpturesCarved++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🛕 Ice sculpture masterpiece — gleams under festival lights.");
        } else if (perfect >= 2) {
            addNews(s, "🛕 Ice sculpture: " + perfect + "/4 perfect cuts.");
        } else {
            addNews(s, "🛕 Ice sculpture shattered.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveYoYo(GameState s, int wow) {
        if (s.month - s.lastYoYoMonth < 2) return ActionResult.fail(s, "Yo-yo cooldown 2 months.");
        s.lastYoYoMonth = s.month;
        s.player().approval = clamp(s.player().approval + wow, 0, 100);
        if (wow >= 4) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🪀 Yo-yo contest: world record — kids cheer!");
        } else if (wow >= 2) {
            addNews(s, "🪀 Yo-yo contest: " + wow + "/4 tricks landed.");
        } else {
            addNews(s, "🪀 Yo-yo strings snapped — humbling.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMountainTrain(GameState s, int correct) {
        if (s.month - s.lastMountainTrainMonth < 3) return ActionResult.fail(s, "Mountain train cooldown 3 months.");
        s.lastMountainTrainMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + correct, 0, 100);
        if (correct >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🚞 Mountain train: smooth tour — postcards everywhere.");
        } else if (correct >= 2) {
            addNews(s, "🚞 Mountain train: " + correct + "/4 perfect leg.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🚞 Mountain train derailed twice.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLanternFestival(GameState s, int harmony) {
        if (s.month - s.lastLanternFestivalMonth < 3) return ActionResult.fail(s, "Lantern festival cooldown 3 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $0.8M.");
        s.lastLanternFestivalMonth = s.month;
        s.player().treasury -= cost;
        s.lanternFestivalsHosted++;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🏮 Lantern festival: sky glows beautifully — international press.");
        } else if (harmony >= 4) {
            addNews(s, "🏮 Lantern festival: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "🏮 Lantern festival: mismatched designs (" + harmony + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBackgammon(GameState s, int wins) {
        if (s.month - s.lastBackgammonMonth < 2) return ActionResult.fail(s, "Backgammon cooldown 2 months.");
        s.lastBackgammonMonth = s.month;
        if (wins >= 2) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎲 Royal Backgammon: champion " + wins + "/3.");
        } else if (wins == 1) {
            addNews(s, "🎲 Backgammon: 1/3.");
        } else {
            addNews(s, "🎲 Backgammon: swept 0/3.");
        }
        return ActionResult.ok(s);
    }

    // Round 93 — interactive minigames

    public static ActionResult resolveRegatta(GameState s, int podium) {
        if (s.month - s.lastRegattaMonth < 2) return ActionResult.fail(s, "Regatta cooldown 2 months.");
        s.lastRegattaMonth = s.month;
        if (podium >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🚣 Regatta gold! Anthem echoes across the harbor.");
        } else if (podium >= 2) {
            addNews(s, "🚣 Regatta: " + podium + "/4 perfect strokes.");
        } else {
            addNews(s, "🚣 Regatta swamped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoasterDesign(GameState s, int thrill) {
        if (s.month - s.lastCoasterDesignMonth < 4) return ActionResult.fail(s, "Coaster build cooldown 4 months.");
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Coaster build costs $2.5M.");
        s.lastCoasterDesignMonth = s.month;
        s.player().treasury -= cost;
        s.coasterDesignsBuilt++;
        long revenue = thrill * 800_000L;
        s.player().treasury += revenue;
        s.tourismLevel = clamp(s.tourismLevel + thrill / 2, 0, 100);
        if (thrill >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎢 Coaster opens — record queues! ($" + (revenue / 1_000_000) + "M).");
        } else if (thrill >= 4) {
            addNews(s, "🎢 Coaster opens — decent ($" + (revenue / 1_000_000) + "M).");
        } else {
            addNews(s, "🎢 Coaster feels tame ($" + (revenue / 1_000_000) + "M).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDinoPark(GameState s, int balance) {
        if (s.month - s.lastDinoParkMonth < 4) return ActionResult.fail(s, "Dino park cooldown 4 months.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Dino park costs $3M.");
        s.lastDinoParkMonth = s.month;
        s.player().treasury -= cost;
        s.dinoParksOpened++;
        long revenue = balance * 700_000L;
        s.player().treasury += revenue;
        s.tourismLevel = clamp(s.tourismLevel + balance / 2, 0, 100);
        if (balance >= 8) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🦖 Dino park is a sensation! Children stream in.");
        } else if (balance >= 4) {
            addNews(s, "🦖 Dino park opens (" + balance + "/10).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🦖 Dino park: a raptor escaped — recall.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMonasteryChants(GameState s, boolean perfect) {
        if (s.month - s.lastMonasteryChantsMonth < 3) return ActionResult.fail(s, "Monastery cooldown 3 months.");
        s.lastMonasteryChantsMonth = s.month;
        if (perfect) {
            s.religiousHarmony = clamp(s.religiousHarmony + 5, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛕 Monastery: chants in perfect order — abbot moved to tears.");
        } else {
            addNews(s, "🛕 Monastery: chants out of order — monks correct quietly.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBuskersFestival(GameState s, int vibe) {
        if (s.month - s.lastBuskersFestivalMonth < 2) return ActionResult.fail(s, "Buskers festival cooldown 2 months.");
        long cost = 300_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $0.3M.");
        s.lastBuskersFestivalMonth = s.month;
        s.player().treasury -= cost;
        s.player().approval = clamp(s.player().approval + vibe / 2, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + vibe / 2, 0, 100);
        if (vibe >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎻 Buskers festival: streets alive — viral clips!");
        } else if (vibe >= 4) {
            addNews(s, "🎻 Buskers festival: pleasant (" + vibe + "/10).");
        } else {
            addNews(s, "🎻 Buskers festival: clashing acts.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBoxingMatch(GameState s, int wins) {
        if (s.month - s.lastBoxingMatchMonth < 3) return ActionResult.fail(s, "Boxing cooldown 3 months.");
        s.lastBoxingMatchMonth = s.month;
        if (wins >= 2) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🥋 Royal Boxing Match: KO! " + wins + "/3 rounds.");
        } else if (wins == 1) {
            addNews(s, "🥋 Boxing: 1/3 — honorable showing.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🥋 Boxing: knocked out.");
        }
        return ActionResult.ok(s);
    }

    // Round 94 — interactive minigames

    public static ActionResult resolveBalloonRace(GameState s, int legs) {
        if (s.month - s.lastBalloonRaceMonth < 3) return ActionResult.fail(s, "Balloon race cooldown 3 months.");
        s.lastBalloonRaceMonth = s.month;
        if (legs >= 4) {
            s.balloonRaceWins++;
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🎈 Balloon race WIN! Skies celebrate.");
        } else if (legs >= 2) {
            addNews(s, "🎈 Balloon race: " + legs + "/4 good legs.");
        } else {
            addNews(s, "🎈 Balloon race: drifted off course.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHonorGuard(GameState s, boolean perfect) {
        if (s.month - s.lastHonorGuardMonth < 3) return ActionResult.fail(s, "Honor guard cooldown 3 months.");
        s.lastHonorGuardMonth = s.month;
        if (perfect) {
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪖 Honor guard drill: precision drew gasps from dignitaries.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 1);
            addNews(s, "🪖 Honor guard fumbled drill — minor headlines.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSunflowerMaze(GameState s, boolean reachedCenter) {
        if (s.month - s.lastSunflowerMazeMonth < 2) return ActionResult.fail(s, "Maze cooldown 2 months.");
        s.lastSunflowerMazeMonth = s.month;
        if (reachedCenter) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🌻 Sunflower maze: reached the center — fairy-tale photos go viral.");
        } else {
            addNews(s, "🌻 Sunflower maze: lost among the stalks.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveJazzJam(GameState s, int groove) {
        if (s.month - s.lastJazzJamMonth < 2) return ActionResult.fail(s, "Jazz jam cooldown 2 months.");
        s.lastJazzJamMonth = s.month;
        s.player().approval = clamp(s.player().approval + groove / 2, 0, 100);
        if (groove >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎷 Jazz jam: in the pocket all night.");
        } else if (groove >= 2) {
            addNews(s, "🎷 Jazz jam: " + groove + "/4 in the groove.");
        } else {
            addNews(s, "🎷 Jazz jam: out of sync.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOffRoadRally(GameState s, int podium) {
        if (s.month - s.lastOffRoadRallyMonth < 3) return ActionResult.fail(s, "Rally cooldown 3 months.");
        s.lastOffRoadRallyMonth = s.month;
        if (podium >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🚙 Off-road rally champion!");
        } else if (podium >= 2) {
            addNews(s, "🚙 Rally: " + podium + "/4 clean stages.");
        } else {
            addNews(s, "🚙 Rally: rolled the truck.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCrossbow(GameState s, int hits) {
        if (s.month - s.lastCrossbowMonth < 2) return ActionResult.fail(s, "Crossbow cooldown 2 months.");
        s.lastCrossbowMonth = s.month;
        if (hits >= 4) {
            s.crossbowBullseyes++;
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎯 Crossbow tournament: " + hits + "/4 bullseyes — champion!");
        } else if (hits >= 2) {
            addNews(s, "🎯 Crossbow: " + hits + "/4 hits.");
        } else {
            addNews(s, "🎯 Crossbow: every bolt off-target.");
        }
        return ActionResult.ok(s);
    }

    // Round 95 — interactive minigames

    public static ActionResult resolveSushiMaster(GameState s, int matches) {
        if (s.month - s.lastSushiMasterMonth < 2) return ActionResult.fail(s, "Sushi master cooldown 2 months.");
        s.lastSushiMasterMonth = s.month;
        if (matches == 3) {
            s.sushiOmakase++;
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🍣 Sushi omakase: chef bows — perfect order!");
        } else if (matches >= 1) {
            addNews(s, "🍣 Sushi: " + matches + "/3 secret ingredients matched.");
        } else {
            addNews(s, "🍣 Sushi: chef quietly disappointed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePoloMatch(GameState s, int goals) {
        if (s.month - s.lastPoloMatchMonth < 3) return ActionResult.fail(s, "Polo cooldown 3 months.");
        s.lastPoloMatchMonth = s.month;
        if (goals >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐎 Polo: hat-trick plus! " + goals + " goals.");
        } else if (goals >= 2) {
            addNews(s, "🐎 Polo: " + goals + " goals.");
        } else {
            addNews(s, "🐎 Polo: shut out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSymphony(GameState s, int score) {
        if (s.month - s.lastSymphonyMonth < 2) return ActionResult.fail(s, "Symphony cooldown 2 months.");
        long cost = 600_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Concert hall costs $0.6M.");
        s.lastSymphonyMonth = s.month;
        s.player().treasury -= cost;
        if (score >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🎻 Symphony: triumphant conducting!");
        } else if (score >= 2) {
            addNews(s, "🎻 Symphony: " + score + "/4 cues nailed.");
        } else {
            addNews(s, "🎻 Symphony: orchestra ignored the baton.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMarsMission(GameState s, int clean) {
        if (s.month - s.lastMarsMissionMonth < 6) return ActionResult.fail(s, "Mars mission cooldown 6 months.");
        long cost = 6_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Mars mission costs $6M.");
        s.lastMarsMissionMonth = s.month;
        s.player().treasury -= cost;
        if (clean >= 4) {
            s.marsLandings++;
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 5, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 5, 0, 100);
            addNews(s, "🚀 Mars landing! Flag planted on the red planet.");
        } else if (clean >= 2) {
            addNews(s, "🚀 Mars: orbit established (" + clean + "/4).");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🚀 Mars mission lost in transit.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWingsuit(GameState s, int clean) {
        if (s.month - s.lastWingsuitMonth < 4) return ActionResult.fail(s, "Wingsuit cooldown 4 months.");
        s.lastWingsuitMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪂 Wingsuit: flawless canyon run — drone footage viral!");
        } else if (clean >= 2) {
            addNews(s, "🪂 Wingsuit: " + clean + "/4 clean dodges.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🪂 Wingsuit crash — parachute saved a life.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSandCastle(GameState s, int perfect) {
        if (s.month - s.lastSandCastleMonth < 2) return ActionResult.fail(s, "Sand castle cooldown 2 months.");
        s.lastSandCastleMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🎨 Sand castle: tower stands proud on the beach.");
        } else if (perfect >= 2) {
            addNews(s, "🎨 Sand castle: " + perfect + "/4 stages right.");
        } else {
            addNews(s, "🎨 Sand castle: collapsed in the surf.");
        }
        return ActionResult.ok(s);
    }

    // Round 96 — interactive minigames

    public static ActionResult resolveDolphinShow(GameState s, int wow) {
        if (s.month - s.lastDolphinShowMonth < 2) return ActionResult.fail(s, "Dolphin show cooldown 2 months.");
        s.lastDolphinShowMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + wow / 2, 0, 100);
        s.player().approval = clamp(s.player().approval + wow / 2, 0, 100);
        if (wow >= 4) {
            addNews(s, "🐬 Dolphin show splashy — kids enthralled.");
        } else if (wow >= 2) {
            addNews(s, "🐬 Dolphin show: " + wow + "/4 tricks landed.");
        } else {
            addNews(s, "🐬 Dolphin show: dolphins refused to perform.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBonsai(GameState s, int perfect) {
        if (s.month - s.lastBonsaiMonth < 3) return ActionResult.fail(s, "Bonsai cooldown 3 months.");
        s.lastBonsaiMonth = s.month;
        if (perfect >= 4) {
            s.bonsaisTrained++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🪴 Bonsai: a living sculpture for the palace.");
        } else if (perfect >= 2) {
            addNews(s, "🪴 Bonsai: " + perfect + "/4 trims correct.");
        } else {
            addNews(s, "🪴 Bonsai over-pruned — withered.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRapBattle(GameState s, int wins) {
        if (s.month - s.lastRapBattleMonth < 2) return ActionResult.fail(s, "Rap battle cooldown 2 months.");
        s.lastRapBattleMonth = s.month;
        if (wins >= 2) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎤 Rap battle: cypher CHAMPION " + wins + "/3.");
        } else if (wins == 1) {
            addNews(s, "🎤 Rap battle: 1/3.");
        } else {
            addNews(s, "🎤 Rap battle: bars roasted by crowd.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSlalom(GameState s, int clean) {
        if (s.month - s.lastSlalomMonth < 3) return ActionResult.fail(s, "Slalom cooldown 3 months.");
        s.lastSlalomMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "⛷ Slalom: medal-winning run!");
        } else if (clean >= 2) {
            addNews(s, "⛷ Slalom: " + clean + "/4 clean gates.");
        } else {
            addNews(s, "⛷ Slalom: wipeout.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePagoda(GameState s, boolean perfect) {
        if (s.month - s.lastPagodaMonth < 4) return ActionResult.fail(s, "Pagoda cooldown 4 months.");
        long cost = 1_800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Pagoda costs $1.8M.");
        s.lastPagodaMonth = s.month;
        s.player().treasury -= cost;
        if (perfect) {
            s.pagodasBuilt++;
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            addNews(s, "🛕 Pagoda complete — silhouette dominates skyline.");
        } else {
            addNews(s, "🛕 Pagoda construction misordered — minor structural issues.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGlassBlowing(GameState s, int perfect) {
        if (s.month - s.lastGlassBlowingMonth < 2) return ActionResult.fail(s, "Glass blowing cooldown 2 months.");
        s.lastGlassBlowingMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🔥 Glass piece: shimmers in display cases worldwide.");
        } else if (perfect >= 2) {
            addNews(s, "🔥 Glass piece: " + perfect + "/4 steps right.");
        } else {
            addNews(s, "🔥 Glass shattered in cooling.");
        }
        return ActionResult.ok(s);
    }

    // Round 97 — interactive minigames

    public static ActionResult resolveMuseumAcq(GameState s, int curation) {
        if (s.month - s.lastMuseumAcqMonth < 3) return ActionResult.fail(s, "Museum cooldown 3 months.");
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Acquisition costs $2.5M.");
        s.lastMuseumAcqMonth = s.month;
        s.player().treasury -= cost;
        s.museumArtifacts += 3;
        s.tourismLevel = clamp(s.tourismLevel + curation / 2, 0, 100);
        if (curation >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🏛 Museum acquires breathtaking collection — global press.");
        } else if (curation >= 4) {
            addNews(s, "🏛 Museum acquisition: solid (" + curation + "/10).");
        } else {
            addNews(s, "🏛 Museum: scattered acquisitions — critics shrug.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveIceHockey(GameState s, int goals) {
        if (s.month - s.lastIceHockeyMonth < 2) return ActionResult.fail(s, "Hockey cooldown 2 months.");
        s.lastIceHockeyMonth = s.month;
        if (goals >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🧊 Hockey: hat trick + 1! Cup raised.");
        } else if (goals >= 2) {
            addNews(s, "🧊 Hockey: " + goals + " plays succeeded.");
        } else {
            addNews(s, "🧊 Hockey: shut out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkylinePhoto(GameState s, int wow) {
        if (s.month - s.lastSkylinePhotoMonth < 2) return ActionResult.fail(s, "Skyline photo cooldown 2 months.");
        s.lastSkylinePhotoMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + wow / 2, 0, 100);
        if (wow >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "📸 Skyline photo viral — postcards in every shop.");
        } else if (wow >= 4) {
            addNews(s, "📸 Skyline photo: nice shots (" + wow + "/10).");
        } else {
            addNews(s, "📸 Skyline photo: bland angles (" + wow + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStainedGlass(GameState s, int harmony) {
        if (s.month - s.lastStainedGlassMonth < 4) return ActionResult.fail(s, "Stained glass cooldown 4 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Window costs $1M.");
        s.lastStainedGlassMonth = s.month;
        s.player().treasury -= cost;
        s.stainedGlassWindows++;
        if (harmony >= 8) {
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🛐 Stained glass window: light dances through symbolism.");
        } else if (harmony >= 5) {
            addNews(s, "🛐 Stained glass: nice work (" + harmony + "/10).");
        } else {
            addNews(s, "🛐 Stained glass: panels clash visually.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMatryoshka(GameState s, int perfect) {
        if (s.month - s.lastMatryoshkaMonth < 2) return ActionResult.fail(s, "Matryoshka cooldown 2 months.");
        s.lastMatryoshkaMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect, 0, 100);
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪆 Matryoshka set: each doll a treasure.");
        } else if (perfect >= 2) {
            addNews(s, "🪆 Matryoshka: " + perfect + "/4 dolls right.");
        } else {
            addNews(s, "🪆 Matryoshka: paint smeared.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSurfContest(GameState s, int score) {
        if (s.month - s.lastSurfContestMonth < 3) return ActionResult.fail(s, "Surf cooldown 3 months.");
        s.lastSurfContestMonth = s.month;
        if (score >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🌊 Surf contest: highest scoring waves!");
        } else if (score >= 2) {
            addNews(s, "🌊 Surf contest: " + score + "/4 strong rides.");
        } else {
            addNews(s, "🌊 Surf contest: wiped out.");
        }
        return ActionResult.ok(s);
    }

    // Round 98 — interactive minigames

    public static ActionResult resolveCalligraphy(GameState s, int perfect) {
        if (s.month - s.lastCalligraphyMonth < 2) return ActionResult.fail(s, "Calligraphy cooldown 2 months.");
        s.lastCalligraphyMonth = s.month;
        if (perfect >= 4) {
            s.calligraphyScrolls++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🎨 Calligraphy scroll: framed in palace hall.");
        } else if (perfect >= 2) {
            addNews(s, "🎨 Calligraphy: " + perfect + "/4 strokes right.");
        } else {
            addNews(s, "🎨 Calligraphy: ink blotched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDebate(GameState s, int correct) {
        if (s.month - s.lastDebateMonth < 3) return ActionResult.fail(s, "Debate cooldown 3 months.");
        s.lastDebateMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct * 2, 0, 100);
        if (correct >= 4) {
            s.electoralIntegrity = clamp(s.electoralIntegrity + 2, 0, 100);
            addNews(s, "🪧 Debate dominated! Press calls it a knockout.");
        } else if (correct >= 2) {
            addNews(s, "🪧 Debate: " + correct + "/4 strong answers.");
        } else {
            addNews(s, "🪧 Debate flopped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEditorial(GameState s, int score) {
        if (s.month - s.lastEditorialMonth < 2) return ActionResult.fail(s, "Editorial cooldown 2 months.");
        s.lastEditorialMonth = s.month;
        if (score >= 8) {
            s.pressFreedomIndex = clamp(s.pressFreedomIndex + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🪶 Editorial: front page sells out — bold journalism!");
        } else if (score >= 5) {
            addNews(s, "🪶 Editorial: balanced (" + score + "/10).");
        } else {
            s.pressFreedomIndex = Math.max(0, s.pressFreedomIndex - 2);
            addNews(s, "🪶 Editorial: weak slate — readers turn away.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOrigami(GameState s, boolean perfect) {
        if (s.month - s.lastOrigamiMonth < 2) return ActionResult.fail(s, "Origami cooldown 2 months.");
        s.lastOrigamiMonth = s.month;
        if (perfect) {
            s.origamiCranes++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "📜 Origami crane: 1000-fold sequence respected.");
        } else {
            addNews(s, "📜 Origami: folds out of order — crumpled crane.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGeyserPark(GameState s, int wow) {
        if (s.month - s.lastGeyserParkMonth < 4) return ActionResult.fail(s, "Geyser park cooldown 4 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Park costs $1.5M.");
        s.lastGeyserParkMonth = s.month;
        s.player().treasury -= cost;
        s.tourismLevel = clamp(s.tourismLevel + wow, 0, 100);
        if (wow >= 8) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            addNews(s, "🌋 Geyser trail: spectacular eruptions — guides booked solid.");
        } else if (wow >= 4) {
            addNews(s, "🌋 Geyser trail: pleasant (" + wow + "/10).");
        } else {
            addNews(s, "🌋 Geyser trail: dormant disappointment.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBouldering(GameState s, int clean) {
        if (s.month - s.lastBoulderingMonth < 2) return ActionResult.fail(s, "Bouldering cooldown 2 months.");
        s.lastBoulderingMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.lifestyleHealth = clamp(s.lifestyleHealth + 2, 0, 100);
            addNews(s, "🧗 Bouldering: topped the V8 — climbing community fans the fire.");
        } else if (clean >= 2) {
            addNews(s, "🧗 Bouldering: " + clean + "/4 grips.");
        } else {
            addNews(s, "🧗 Bouldering: peeled off the wall.");
        }
        return ActionResult.ok(s);
    }

    // Round 99 — interactive minigames

    public static ActionResult resolveCathedralBells(GameState s, int perfect) {
        if (s.month - s.lastCathedralBellsMonth < 2) return ActionResult.fail(s, "Cathedral bells cooldown 2 months.");
        s.lastCathedralBellsMonth = s.month;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🔔 Bells ring true across the city — citizens pause to listen.");
        } else if (perfect >= 2) {
            addNews(s, "🔔 Bells: " + perfect + "/4 clean rings.");
        } else {
            addNews(s, "🔔 Bells: discordant peal.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDressage(GameState s, int perfect) {
        if (s.month - s.lastDressageMonth < 3) return ActionResult.fail(s, "Dressage cooldown 3 months.");
        s.lastDressageMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🐎 Dressage gold medal — judges spellbound.");
        } else if (perfect >= 2) {
            addNews(s, "🐎 Dressage: " + perfect + "/4 perfect movements.");
        } else {
            addNews(s, "🐎 Dressage: horse broke gait.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFencing(GameState s, int wins) {
        if (s.month - s.lastFencingMonth < 2) return ActionResult.fail(s, "Fencing cooldown 2 months.");
        s.lastFencingMonth = s.month;
        if (wins >= 2) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🤺 Fencing: bout won " + wins + "/3.");
        } else if (wins == 1) {
            addNews(s, "🤺 Fencing: 1/3 — honorable.");
        } else {
            addNews(s, "🤺 Fencing: touched out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMushroomForage(GameState s, int safe) {
        if (s.month - s.lastMushroomForageMonth < 2) return ActionResult.fail(s, "Mushroom cooldown 2 months.");
        s.lastMushroomForageMonth = s.month;
        s.player().treasury += safe * 250_000L;
        if (safe >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🍄 Mushroom forage: gourmet basket ($" + (safe * 250) + "K).");
        } else if (safe >= 2) {
            addNews(s, "🍄 Mushroom forage: " + safe + "/4 safe finds.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🍄 Foraged the wrong species — hospital visits.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDragonBoat(GameState s, int podium) {
        if (s.month - s.lastDragonBoatMonth < 2) return ActionResult.fail(s, "Dragon boat cooldown 2 months.");
        s.lastDragonBoatMonth = s.month;
        if (podium >= 4) {
            s.dragonBoatWins++;
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🐉 Dragon boat race won — drums echo across the river!");
        } else if (podium >= 2) {
            addNews(s, "🐉 Dragon boat: " + podium + "/4 strong strokes.");
        } else {
            addNews(s, "🐉 Dragon boat: capsized.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSafari(GameState s, int balance) {
        if (s.month - s.lastSafariMonth < 4) return ActionResult.fail(s, "Safari cooldown 4 months.");
        long cost = 1_800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Safari reserve costs $1.8M.");
        s.lastSafariMonth = s.month;
        s.player().treasury -= cost;
        s.safariReservesOpened++;
        s.biodiversityIndex = clamp(s.biodiversityIndex + 3, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + balance / 2, 0, 100);
        if (balance >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🦒 Safari reserve: ecological gem opens to acclaim.");
        } else if (balance >= 4) {
            addNews(s, "🦒 Safari reserve: balanced (" + balance + "/10).");
        } else {
            addNews(s, "🦒 Safari reserve: poor ecosystem mix (" + balance + "/10).");
        }
        return ActionResult.ok(s);
    }

    // Round 100 — interactive minigames

    public static ActionResult resolvePodcast(GameState s, int score) {
        if (s.month - s.lastPodcastMonth < 2) return ActionResult.fail(s, "Podcast cooldown 2 months.");
        s.lastPodcastMonth = s.month;
        s.podcastSeasons++;
        s.player().approval = clamp(s.player().approval + score / 2, 0, 100);
        if (score >= 8) {
            s.pressFreedomIndex = clamp(s.pressFreedomIndex + 2, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎙 Royal Podcast: top of the charts!");
        } else if (score >= 4) {
            addNews(s, "🎙 Royal Podcast: solid season (" + score + "/10).");
        } else {
            addNews(s, "🎙 Royal Podcast: cancelled mid-season.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMarathon(GameState s, int perfect) {
        if (s.month - s.lastMarathonMonth < 3) return ActionResult.fail(s, "Marathon cooldown 3 months.");
        s.lastMarathonMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.lifestyleHealth = clamp(s.lifestyleHealth + 2, 0, 100);
            addNews(s, "🛼 Marathon: presidential PB — fitness icon!");
        } else if (perfect >= 2) {
            addNews(s, "🛼 Marathon: " + perfect + "/4 splits right.");
        } else {
            addNews(s, "🛼 Marathon: hit the wall.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSteamLoco(GameState s, int perfect) {
        if (s.month - s.lastSteamLocoMonth < 3) return ActionResult.fail(s, "Steam loco cooldown 3 months.");
        s.lastSteamLocoMonth = s.month;
        s.railNetworkLevel = Math.min(3, s.railNetworkLevel + (perfect >= 3 ? 1 : 0));
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 3, 0, 100);
            addNews(s, "🚂 Steam loco: ran like a dream — orders pour in.");
        } else if (perfect >= 2) {
            addNews(s, "🚂 Steam loco: " + perfect + "/4 stages clean.");
        } else {
            addNews(s, "🚂 Steam loco: pressure blew on the test run.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSatConstellation(GameState s, int coverage) {
        if (s.month - s.lastSatConstellationMonth < 4) return ActionResult.fail(s, "Satellite constellation cooldown 4 months.");
        long cost = 4_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Constellation costs $4M.");
        s.lastSatConstellationMonth = s.month;
        s.player().treasury -= cost;
        s.satelliteCount += 3;
        if (coverage >= 8) {
            s.broadbandCoverage = clamp(s.broadbandCoverage + 5, 0, 100);
            s.cyberDefense = clamp(s.cyberDefense + 3, 0, 100);
            addNews(s, "🛰 Satellite constellation: blanket coverage from orbit!");
        } else if (coverage >= 4) {
            s.broadbandCoverage = clamp(s.broadbandCoverage + 2, 0, 100);
            addNews(s, "🛰 Constellation: partial coverage (" + coverage + "/10).");
        } else {
            addNews(s, "🛰 Constellation: redundant launches — waste.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSwatDrill(GameState s, int perfect) {
        if (s.month - s.lastSwatDrillMonth < 3) return ActionResult.fail(s, "SWAT drill cooldown 3 months.");
        s.lastSwatDrillMonth = s.month;
        if (perfect >= 4) {
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.crimeRate = Math.max(0, s.crimeRate - 3);
            addNews(s, "🪖 SWAT drill perfect — hostage rescue exemplary.");
        } else if (perfect >= 2) {
            addNews(s, "🪖 SWAT drill: " + perfect + "/4 stack positions correct.");
        } else {
            addNews(s, "🪖 SWAT drill: friendly fire incident.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoopFounding(GameState s, int score) {
        if (s.month - s.lastCoopFoundingMonth < 3) return ActionResult.fail(s, "Cooperative cooldown 3 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Founding costs $0.8M.");
        s.lastCoopFoundingMonth = s.month;
        s.player().treasury -= cost;
        s.coopsFounded++;
        if (score >= 8) {
            s.financialInclusion = clamp(s.financialInclusion + 3, 0, 100);
            s.inclusionIndex = clamp(s.inclusionIndex + 2, 0, 100);
            addNews(s, "🛒 Cooperative founded — neighborhoods rally.");
        } else if (score >= 4) {
            s.financialInclusion = clamp(s.financialInclusion + 1, 0, 100);
            addNews(s, "🛒 Cooperative: modest start (" + score + "/10).");
        } else {
            addNews(s, "🛒 Cooperative: charter clauses fight each other.");
        }
        return ActionResult.ok(s);
    }

    // Round 101 — interactive minigames

    public static ActionResult resolveBullfight(GameState s, int clean) {
        if (s.month - s.lastBullfightMonth < 3) return ActionResult.fail(s, "Bullfight cooldown 3 months.");
        s.lastBullfightMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🐂 Bullfight festival: ole! Crowd roars.");
        } else if (clean >= 2) {
            addNews(s, "🐂 Bullfight: " + clean + "/4 elegant passes.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🐂 Bullfight: gored on national TV.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAkashicLib(GameState s, int score) {
        if (s.month - s.lastAkashicMonth < 4) return ActionResult.fail(s, "Library acquisition cooldown 4 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Acquisition costs $1.5M.");
        s.lastAkashicMonth = s.month;
        s.player().treasury -= cost;
        s.akashicScrollsCollected += 3;
        if (score >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            s.universityCount = Math.min(5, s.universityCount + 1);
            addNews(s, "📚 Akashic scrolls: scholars travel from afar to study.");
        } else if (score >= 4) {
            addNews(s, "📚 Library acquisition: useful pieces (" + score + "/10).");
        } else {
            addNews(s, "📚 Library acquisition: dubious scrolls (" + score + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTriathlon(GameState s, int perfect) {
        if (s.month - s.lastTriathlonMonth < 3) return ActionResult.fail(s, "Triathlon cooldown 3 months.");
        s.lastTriathlonMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.lifestyleHealth = clamp(s.lifestyleHealth + 3, 0, 100);
            addNews(s, "🏊 Triathlon: presidential podium!");
        } else if (perfect >= 2) {
            addNews(s, "🏊 Triathlon: " + perfect + "/4 transitions right.");
        } else {
            addNews(s, "🏊 Triathlon: cramped in the run.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAuroraFestival(GameState s, int harmony) {
        if (s.month - s.lastAuroraFestivalMonth < 3) return ActionResult.fail(s, "Aurora festival cooldown 3 months.");
        long cost = 900_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $0.9M.");
        s.lastAuroraFestivalMonth = s.month;
        s.player().treasury -= cost;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🌌 Aurora festival: ribbon of color over the city.");
        } else if (harmony >= 4) {
            addNews(s, "🌌 Aurora festival: lovely (" + harmony + "/10).");
        } else {
            addNews(s, "🌌 Aurora festival: clashing lights.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSteeplechase(GameState s, int clean) {
        if (s.month - s.lastSteeplechaseMonth < 3) return ActionResult.fail(s, "Steeplechase cooldown 3 months.");
        s.lastSteeplechaseMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🐎 Steeplechase: clean victory at the wire!");
        } else if (clean >= 2) {
            addNews(s, "🐎 Steeplechase: " + clean + "/4 clean fences.");
        } else {
            addNews(s, "🐎 Steeplechase: refused at the water jump.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBmxPark(GameState s, int wow) {
        if (s.month - s.lastBmxParkMonth < 2) return ActionResult.fail(s, "BMX park cooldown 2 months.");
        s.lastBmxParkMonth = s.month;
        s.bmxParksOpened++;
        if (wow >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
            addNews(s, "🚲 BMX park: tricks land — youth scene buzzing.");
        } else if (wow >= 2) {
            addNews(s, "🚲 BMX park: " + wow + "/4 tricks landed.");
        } else {
            addNews(s, "🚲 BMX park: wipe-out on the half-pipe.");
        }
        return ActionResult.ok(s);
    }

    // Round 102 — interactive minigames

    public static ActionResult resolveBugler(GameState s, int perfect) {
        if (s.month - s.lastBuglerMonth < 2) return ActionResult.fail(s, "Bugler cooldown 2 months.");
        s.lastBuglerMonth = s.month;
        if (perfect >= 4) {
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🎺 Bugler: every call clarion-clear.");
        } else if (perfect >= 2) {
            addNews(s, "🎺 Bugler: " + perfect + "/4 calls right.");
        } else {
            addNews(s, "🎺 Bugler: confused the brigade.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFireworks(GameState s, int wow) {
        if (s.month - s.lastFireworksMonth < 3) return ActionResult.fail(s, "Fireworks cooldown 3 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Fireworks cost $1.2M.");
        s.lastFireworksMonth = s.month;
        s.player().treasury -= cost;
        s.fireworksFestivals++;
        if (wow >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🧨 Fireworks: sky thunders — international cameras roll.");
        } else if (wow >= 4) {
            addNews(s, "🧨 Fireworks: pleasant (" + wow + "/10).");
        } else {
            addNews(s, "🧨 Fireworks: a dud spectacle.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLatteArt(GameState s, int perfect) {
        if (s.month - s.lastLatteArtMonth < 2) return ActionResult.fail(s, "Latte cooldown 2 months.");
        s.lastLatteArtMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "☕ Latte art: barista bows — pour was poetry.");
        } else if (perfect >= 2) {
            addNews(s, "☕ Latte art: " + perfect + "/4 designs.");
        } else {
            addNews(s, "☕ Latte art: foam fail.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEagleRehab(GameState s, int correct) {
        if (s.month - s.lastEagleRehabMonth < 3) return ActionResult.fail(s, "Eagle rehab cooldown 3 months.");
        s.lastEagleRehabMonth = s.month;
        if (correct >= 4) {
            s.eaglesReleased++;
            s.biodiversityIndex = clamp(s.biodiversityIndex + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦅 Eagle rehab: bird soars back to wild — tears in the crowd.");
        } else if (correct >= 2) {
            addNews(s, "🦅 Eagle rehab: " + correct + "/4 calls right.");
        } else {
            addNews(s, "🦅 Eagle rehab: bird remained in care.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWhaleWatch(GameState s, int sightings) {
        if (s.month - s.lastWhaleWatchMonth < 2) return ActionResult.fail(s, "Whale watching cooldown 2 months.");
        s.lastWhaleWatchMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + sightings, 0, 100);
        if (sightings >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🐬 Whale watching: pod surfaces — magical morning!");
        } else if (sightings >= 2) {
            addNews(s, "🐬 Whale watching: " + sightings + "/4 sightings.");
        } else {
            addNews(s, "🐬 Whale watching: empty seas.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePinata(GameState s, int hits) {
        if (s.month - s.lastPinataMonth < 2) return ActionResult.fail(s, "Pinata cooldown 2 months.");
        s.lastPinataMonth = s.month;
        s.player().approval = clamp(s.player().approval + hits, 0, 100);
        if (hits >= 4) {
            addNews(s, "🪅 Pinata: smashed in 4 swings — candy everywhere!");
        } else if (hits >= 2) {
            addNews(s, "🪅 Pinata: " + hits + "/4 solid hits.");
        } else {
            addNews(s, "🪅 Pinata: missed every swing.");
        }
        return ActionResult.ok(s);
    }

    // Round 103 — interactive minigames

    public static ActionResult resolveVrArcade(GameState s, int score) {
        if (s.month - s.lastVrArcadeMonth < 3) return ActionResult.fail(s, "VR arcade cooldown 3 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "VR arcade costs $1.5M.");
        s.lastVrArcadeMonth = s.month;
        s.player().treasury -= cost;
        s.vrArcadeOpenings++;
        s.tourismLevel = clamp(s.tourismLevel + score / 2, 0, 100);
        if (score >= 8) {
            s.startupIndex = clamp(s.startupIndex + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎮 VR arcade: queues out the door — gaming culture booming!");
        } else if (score >= 4) {
            addNews(s, "🎮 VR arcade: solid traffic (" + score + "/10).");
        } else {
            addNews(s, "🎮 VR arcade: mismatched games (" + score + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStupa(GameState s, boolean perfect) {
        if (s.month - s.lastStupaMonth < 4) return ActionResult.fail(s, "Stupa cooldown 4 months.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Stupa costs $2M.");
        s.lastStupaMonth = s.month;
        s.player().treasury -= cost;
        if (perfect) {
            s.stupasBuilt++;
            s.religiousHarmony = clamp(s.religiousHarmony + 5, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🛕 Stupa consecrated — pilgrims arrive in droves.");
        } else {
            addNews(s, "🛕 Stupa: mantras out of order, ceremony muted.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveShowJumping(GameState s, int clean) {
        if (s.month - s.lastShowJumpingMonth < 2) return ActionResult.fail(s, "Show jumping cooldown 2 months.");
        s.lastShowJumpingMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐎 Show jumping: clear round!");
        } else if (clean >= 2) {
            addNews(s, "🐎 Show jumping: " + clean + "/4 clean fences.");
        } else {
            addNews(s, "🐎 Show jumping: rails everywhere.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHotPepper(GameState s, int survived) {
        if (s.month - s.lastHotPepperMonth < 2) return ActionResult.fail(s, "Hot pepper cooldown 2 months.");
        s.lastHotPepperMonth = s.month;
        if (survived >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🌶 Hot pepper champion! Sauce companies offer endorsements.");
        } else if (survived >= 2) {
            addNews(s, "🌶 Hot pepper: " + survived + "/4 rounds endured.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🌶 Hot pepper: collapsed early.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCableCar(GameState s, int perfect) {
        if (s.month - s.lastCableCarMonth < 3) return ActionResult.fail(s, "Cable car cooldown 3 months.");
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Cable car costs $2.5M.");
        s.lastCableCarMonth = s.month;
        s.player().treasury -= cost;
        s.tourismLevel = clamp(s.tourismLevel + perfect, 0, 100);
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🚠 Cable car: smooth opening — scenic mountain ride viral.");
        } else if (perfect >= 2) {
            addNews(s, "🚠 Cable car: " + perfect + "/4 stations smooth.");
        } else {
            addNews(s, "🚠 Cable car: stuck mid-ride.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkydiveForm(GameState s, int held) {
        if (s.month - s.lastSkydiveFormMonth < 4) return ActionResult.fail(s, "Skydive formation cooldown 4 months.");
        s.lastSkydiveFormMonth = s.month;
        if (held >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🛬 Skydive formation: textbook freefall art.");
        } else if (held >= 2) {
            addNews(s, "🛬 Skydive formation: " + held + "/4 grips held.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🛬 Skydive formation broke up — scrambling chutes.");
        }
        return ActionResult.ok(s);
    }

    // Round 104 — interactive minigames

    public static ActionResult resolveCricketMatch(GameState s, int runs) {
        if (s.month - s.lastCricketMatchMonth < 3) return ActionResult.fail(s, "Cricket cooldown 3 months.");
        s.lastCricketMatchMonth = s.month;
        if (runs >= 4) {
            s.cricketCenturies++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🏏 Cricket: presidential century! Stadium on its feet.");
        } else if (runs >= 2) {
            addNews(s, "🏏 Cricket: " + runs + "/4 boundary shots.");
        } else {
            addNews(s, "🏏 Cricket: bowled out for a duck.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBaseJump(GameState s, int clean) {
        if (s.month - s.lastBaseJumpMonth < 4) return ActionResult.fail(s, "BASE jump cooldown 4 months.");
        s.lastBaseJumpMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪂 BASE jump: clean 4/4 — extreme sports community wild.");
        } else if (clean >= 2) {
            addNews(s, "🪂 BASE jump: " + clean + "/4 clean exits.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 4);
            addNews(s, "🪂 BASE jump: rescue chopper deployed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSteampunkFest(GameState s, int wow) {
        if (s.month - s.lastSteampunkMonth < 3) return ActionResult.fail(s, "Steampunk festival cooldown 3 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $1M.");
        s.lastSteampunkMonth = s.month;
        s.player().treasury -= cost;
        s.tourismLevel = clamp(s.tourismLevel + wow / 2, 0, 100);
        if (wow >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🚂 Steampunk fest: bronze gears glow — cosplayers everywhere.");
        } else if (wow >= 4) {
            addNews(s, "🚂 Steampunk fest: decent turnout (" + wow + "/10).");
        } else {
            addNews(s, "🚂 Steampunk fest: clashing attractions (" + wow + "/10).");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSandGarden(GameState s, int perfect) {
        if (s.month - s.lastSandGardenMonth < 3) return ActionResult.fail(s, "Sand garden cooldown 3 months.");
        s.lastSandGardenMonth = s.month;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🌾 Sand garden: meditative perfection.");
        } else if (perfect >= 2) {
            addNews(s, "🌾 Sand garden: " + perfect + "/4 sections clean.");
        } else {
            addNews(s, "🌾 Sand garden: footprints ruin the rakes.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTramcar(GameState s, int score) {
        if (s.month - s.lastTramcarMonth < 3) return ActionResult.fail(s, "Tramcar cooldown 3 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Restoration costs $0.8M.");
        s.lastTramcarMonth = s.month;
        s.player().treasury -= cost;
        s.tramcarsRestored++;
        s.tourismLevel = clamp(s.tourismLevel + score / 2, 0, 100);
        if (score >= 8) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🚞 Tramcar: heritage restoration — riders queue daily.");
        } else if (score >= 4) {
            addNews(s, "🚞 Tramcar: serviceable (" + score + "/10).");
        } else {
            addNews(s, "🚞 Tramcar: ill-matched fittings.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCarillon(GameState s, int perfect) {
        if (s.month - s.lastCarillonMonth < 2) return ActionResult.fail(s, "Carillon cooldown 2 months.");
        s.lastCarillonMonth = s.month;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🔔 Carillon: bells sing across the city.");
        } else if (perfect >= 2) {
            addNews(s, "🔔 Carillon: " + perfect + "/4 right chimes.");
        } else {
            addNews(s, "🔔 Carillon: discordant peal.");
        }
        return ActionResult.ok(s);
    }

    // Round 105 — interactive minigames

    public static ActionResult resolveViolinMaker(GameState s, int perfect) {
        if (s.month - s.lastViolinMakerMonth < 3) return ActionResult.fail(s, "Violin shop cooldown 3 months.");
        s.lastViolinMakerMonth = s.month;
        if (perfect >= 4) {
            s.violinsCrafted++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 2, 0, 100);
            addNews(s, "🎻 Violin: tone like spun gold — luthiers worldwide whisper.");
        } else if (perfect >= 2) {
            addNews(s, "🎻 Violin: " + perfect + "/4 right steps.");
        } else {
            addNews(s, "🎻 Violin: warped in clamping.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCastleTour(GameState s, int score) {
        if (s.month - s.lastCastleTourMonth < 2) return ActionResult.fail(s, "Castle tour cooldown 2 months.");
        s.lastCastleTourMonth = s.month;
        s.castleToursHosted++;
        s.tourismLevel = clamp(s.tourismLevel + score / 2, 0, 100);
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🏰 Castle tour: rave reviews — bookings sell out.");
        } else if (score >= 4) {
            addNews(s, "🏰 Castle tour: pleasant (" + score + "/10).");
        } else {
            addNews(s, "🏰 Castle tour: rooms felt disconnected.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStonemason(GameState s, int perfect) {
        if (s.month - s.lastStonemasonMonth < 3) return ActionResult.fail(s, "Stonemason cooldown 3 months.");
        s.lastStonemasonMonth = s.month;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 2, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪨 Stonemason: relief carved with such precision — guild applauds.");
        } else if (perfect >= 2) {
            addNews(s, "🪨 Stonemason: " + perfect + "/4 clean cuts.");
        } else {
            addNews(s, "🪨 Stonemason: stone cracked.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMonasteryBrew(GameState s, int perfect) {
        if (s.month - s.lastMonasteryBrewMonth < 3) return ActionResult.fail(s, "Brewery cooldown 3 months.");
        s.lastMonasteryBrewMonth = s.month;
        long revenue = perfect * 400_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            addNews(s, "🍺 Monastery brew: trappist-grade — orders pour in ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍺 Monastery brew: " + perfect + "/4 stages right.");
        } else {
            addNews(s, "🍺 Monastery brew: skunked.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBeatBox(GameState s, int wins) {
        if (s.month - s.lastBeatBoxMonth < 2) return ActionResult.fail(s, "Beatbox cooldown 2 months.");
        s.lastBeatBoxMonth = s.month;
        if (wins >= 2) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎤 Beatbox: " + wins + "/3 — vocal percussion king!");
        } else if (wins == 1) {
            addNews(s, "🎤 Beatbox: 1/3.");
        } else {
            addNews(s, "🎤 Beatbox: out of breath, out of bars.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCavalryCharge(GameState s, int correct) {
        if (s.month - s.lastCavalryChargeMonth < 3) return ActionResult.fail(s, "Cavalry charge cooldown 3 months.");
        s.lastCavalryChargeMonth = s.month;
        if (correct >= 4) {
            s.player().military = clamp(s.player().military + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🪖 Cavalry charge: textbook maneuvers — observers awed.");
        } else if (correct >= 2) {
            addNews(s, "🪖 Cavalry charge: " + correct + "/4 correct calls.");
        } else {
            addNews(s, "🪖 Cavalry charge: line broke.");
        }
        return ActionResult.ok(s);
    }

    // Round 106 — interactive minigames

    public static ActionResult resolveLighthouse(GameState s, boolean perfect) {
        if (s.month - s.lastLighthouseMonth < 4) return ActionResult.fail(s, "Lighthouse cooldown 4 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Restoration costs $1.5M.");
        s.lastLighthouseMonth = s.month;
        s.player().treasury -= cost;
        if (perfect) {
            s.lighthousesRestored++;
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛕 Lighthouse restored — beacon visible from sea.");
        } else {
            addNews(s, "🛕 Lighthouse work out of order — lamp unlit.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCrosswordFinal(GameState s, int correct) {
        if (s.month - s.lastCrosswordFinalMonth < 2) return ActionResult.fail(s, "Crossword cooldown 2 months.");
        s.lastCrosswordFinalMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        if (correct >= 4) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🎯 Crossword final: perfect grid!");
        } else if (correct >= 2) {
            addNews(s, "🎯 Crossword: " + correct + "/4 clues right.");
        } else {
            addNews(s, "🎯 Crossword: blanks across the board.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAquariumFeed(GameState s, int correct) {
        if (s.month - s.lastAquariumFeedMonth < 2) return ActionResult.fail(s, "Aquarium feeding cooldown 2 months.");
        s.lastAquariumFeedMonth = s.month;
        if (correct >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            addNews(s, "🐢 Aquarium feeding: every species thrives.");
        } else if (correct >= 2) {
            addNews(s, "🐢 Aquarium feeding: " + correct + "/4 right.");
        } else {
            addNews(s, "🐢 Aquarium feeding: misfed — some fish floating.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveQuillSale(GameState s, int score) {
        if (s.month - s.lastQuillSaleMonth < 2) return ActionResult.fail(s, "Quill sale cooldown 2 months.");
        s.lastQuillSaleMonth = s.month;
        long revenue = score * 200_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪶 Quill sale: limited edition sells out ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🪶 Quill sale: modest (" + score + "/10).");
        } else {
            addNews(s, "🪶 Quill sale: ink ran in the rain.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePipeOrgan(GameState s, int perfect) {
        if (s.month - s.lastPipeOrganMonth < 3) return ActionResult.fail(s, "Pipe organ cooldown 3 months.");
        s.lastPipeOrganMonth = s.month;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎼 Pipe organ recital: cathedral shakes with sound!");
        } else if (perfect >= 2) {
            addNews(s, "🎼 Pipe organ: " + perfect + "/4 cues right.");
        } else {
            addNews(s, "🎼 Pipe organ: stops misset.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveArchitecture(GameState s, int score) {
        if (s.month - s.lastArchitectureMonth < 4) return ActionResult.fail(s, "Architecture contest cooldown 4 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Contest costs $1.2M.");
        s.lastArchitectureMonth = s.month;
        s.player().treasury -= cost;
        s.architectureContestsHeld++;
        if (score >= 8) {
            s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 3, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🏛 Architecture contest: design icons emerge.");
        } else if (score >= 4) {
            s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 1, 0, 100);
            addNews(s, "🏛 Architecture: workable winners (" + score + "/10).");
        } else {
            addNews(s, "🏛 Architecture contest: visually clashing entries.");
        }
        return ActionResult.ok(s);
    }

    // Round 107 — interactive minigames

    public static ActionResult resolveSyncSwim(GameState s, int perfect) {
        if (s.month - s.lastSyncSwimMonth < 3) return ActionResult.fail(s, "Sync swim cooldown 3 months.");
        s.lastSyncSwimMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🏊 Synchronized swim: golden routine — judges 10s.");
        } else if (perfect >= 2) {
            addNews(s, "🏊 Sync swim: " + perfect + "/4 moves clean.");
        } else {
            addNews(s, "🏊 Sync swim: missed cues, swim caps slipped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTalkShow(GameState s, int correct) {
        if (s.month - s.lastTalkShowMonth < 2) return ActionResult.fail(s, "Talk show cooldown 2 months.");
        s.lastTalkShowMonth = s.month;
        s.talkShowSeasons++;
        s.player().approval = clamp(s.player().approval + correct, 0, 100);
        if (correct >= 4) {
            s.pressFreedomIndex = clamp(s.pressFreedomIndex + 1, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎤 Talk show: chart-topping interviews!");
        } else if (correct >= 2) {
            addNews(s, "🎤 Talk show: " + correct + "/4 right approaches.");
        } else {
            addNews(s, "🎤 Talk show: awkward silences.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAntiqueAppraisal(GameState s, int correct) {
        if (s.month - s.lastAntiqueApprMonth < 2) return ActionResult.fail(s, "Antique cooldown 2 months.");
        s.lastAntiqueApprMonth = s.month;
        long revenue = correct * 400_000L;
        s.player().treasury += revenue;
        if (correct >= 4) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🪙 Antique appraisal: every valuation hit! ($" + (revenue / 1000) + "K).");
        } else if (correct >= 2) {
            addNews(s, "🪙 Antique appraisal: " + correct + "/4 right ($" + (revenue / 1000) + "K).");
        } else {
            addNews(s, "🪙 Antique appraisal: bidders walked out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMaglev(GameState s, int perfect) {
        if (s.month - s.lastMaglevMonth < 4) return ActionResult.fail(s, "Maglev cooldown 4 months.");
        long cost = 3_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Maglev test costs $3.5M.");
        s.lastMaglevMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.railNetworkLevel = Math.min(3, s.railNetworkLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 3, 0, 100);
            addNews(s, "🚄 Maglev test: record speeds — engineers giddy.");
        } else if (perfect >= 2) {
            addNews(s, "🚄 Maglev: " + perfect + "/4 phases clean.");
        } else {
            addNews(s, "🚄 Maglev: levitation lost in test.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTightrope(GameState s, int balanced) {
        if (s.month - s.lastTightropeMonth < 2) return ActionResult.fail(s, "Tightrope cooldown 2 months.");
        s.lastTightropeMonth = s.month;
        if (balanced >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🪂 Tightrope: walked across without a wobble!");
        } else if (balanced >= 2) {
            addNews(s, "🪂 Tightrope: " + balanced + "/4 steady steps.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🪂 Tightrope: fell into the safety net.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSpaceTourism(GameState s, int demand) {
        if (s.month - s.lastSpaceTourismMonth < 5) return ActionResult.fail(s, "Space tourism cooldown 5 months.");
        long cost = 5_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Space tourism costs $5M.");
        s.lastSpaceTourismMonth = s.month;
        s.player().treasury -= cost;
        s.spaceTouristsLaunched += 3;
        long revenue = demand * 2_000_000L;
        s.player().treasury += revenue;
        s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
        if (demand >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            addNews(s, "🚀 Space tourism: sold-out flights ($" + (revenue / 1_000_000) + "M)!");
        } else if (demand >= 4) {
            addNews(s, "🚀 Space tourism: demand modest (" + demand + "/10).");
        } else {
            addNews(s, "🚀 Space tourism: packages mismatched.");
        }
        return ActionResult.ok(s);
    }

    // Round 108 — interactive minigames

    public static ActionResult resolvePenguinMigration(GameState s, int correct) {
        if (s.month - s.lastPenguinMigrationMonth < 3) return ActionResult.fail(s, "Penguin migration cooldown 3 months.");
        s.lastPenguinMigrationMonth = s.month;
        if (correct >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🐧 Penguin migration: colony safely escorted to nesting!");
        } else if (correct >= 2) {
            addNews(s, "🐧 Penguin migration: " + correct + "/4 paths right.");
        } else {
            addNews(s, "🐧 Penguin migration: predators picked off stragglers.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePicklePack(GameState s, int score) {
        if (s.month - s.lastPicklePackMonth < 2) return ActionResult.fail(s, "Pickle pack cooldown 2 months.");
        s.lastPicklePackMonth = s.month;
        s.picklePacksShipped++;
        long revenue = score * 250_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🥒 Pickle pack: gourmet jars sell out ($" + (revenue / 1000) + "K)!");
        } else if (score >= 4) {
            addNews(s, "🥒 Pickle pack: solid sales (" + score + "/10).");
        } else {
            addNews(s, "🥒 Pickle pack: brine off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePonyExpress(GameState s, int delivered) {
        if (s.month - s.lastPonyExpressMonth < 2) return ActionResult.fail(s, "Pony express cooldown 2 months.");
        s.lastPonyExpressMonth = s.month;
        long revenue = delivered * 300_000L;
        s.player().treasury += revenue;
        if (delivered >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🐎 Pony Express: every dispatch arrived ($" + (revenue / 1000) + "K).");
        } else if (delivered >= 2) {
            addNews(s, "🐎 Pony Express: " + delivered + "/4 delivered.");
        } else {
            addNews(s, "🐎 Pony Express: bandits ambushed riders.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMiningCart(GameState s, int safe) {
        if (s.month - s.lastMiningCartMonth < 2) return ActionResult.fail(s, "Mining cart cooldown 2 months.");
        s.lastMiningCartMonth = s.month;
        long revenue = safe * 350_000L;
        s.player().treasury += revenue;
        if (safe >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "⛏ Mining cart: full haul brought to surface ($" + (revenue / 1000) + "K).");
        } else if (safe >= 2) {
            addNews(s, "⛏ Mining cart: " + safe + "/4 sections cleared.");
        } else {
            addNews(s, "⛏ Mining cart: derailed in the shaft.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChildrensChoir(GameState s, int perfect) {
        if (s.month - s.lastChildrensChoirMonth < 2) return ActionResult.fail(s, "Choir cooldown 2 months.");
        s.lastChildrensChoirMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎤 Children's choir: angelic — nation tears up.");
        } else if (perfect >= 2) {
            addNews(s, "🎤 Choir: " + perfect + "/4 cues nailed.");
        } else {
            addNews(s, "🎤 Choir: cracked notes.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGeisha(GameState s, int perfect) {
        if (s.month - s.lastGeishaMonth < 3) return ActionResult.fail(s, "Geisha performance cooldown 3 months.");
        s.lastGeishaMonth = s.month;
        s.geishaPerformances++;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "👘 Geisha performance: traditional arts shine — visitors awed.");
        } else if (perfect >= 2) {
            addNews(s, "👘 Geisha performance: " + perfect + "/4 acts right.");
        } else {
            addNews(s, "👘 Geisha performance: missed the mood.");
        }
        return ActionResult.ok(s);
    }

    // Round 109 — interactive minigames

    public static ActionResult resolveTigerPatrol(GameState s, int correct) {
        if (s.month - s.lastTigerPatrolMonth < 3) return ActionResult.fail(s, "Tiger patrol cooldown 3 months.");
        s.lastTigerPatrolMonth = s.month;
        if (correct >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🐯 Tiger reserve: poachers thwarted — cubs spotted.");
        } else if (correct >= 2) {
            addNews(s, "🐯 Tiger patrol: " + correct + "/4 zones secured.");
        } else {
            s.biodiversityIndex = Math.max(0, s.biodiversityIndex - 2);
            addNews(s, "🐯 Tiger patrol: poachers slipped through.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFresco(GameState s, int perfect) {
        if (s.month - s.lastFrescoMonth < 3) return ActionResult.fail(s, "Fresco cooldown 3 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Fresco costs $1M.");
        s.lastFrescoMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🛕 Fresco restored — colors sing again.");
        } else if (perfect >= 2) {
            addNews(s, "🛕 Fresco: " + perfect + "/4 panels right.");
        } else {
            addNews(s, "🛕 Fresco: ruined a section.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTreePlanting(GameState s, int score) {
        if (s.month - s.lastTreePlantingMonth < 2) return ActionResult.fail(s, "Tree planting cooldown 2 months.");
        s.lastTreePlantingMonth = s.month;
        s.treesPlanted += 1000 * score;
        s.forestCover = clamp(s.forestCover + score / 2, 0, 100);
        s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🌳 Tree planting day: forests grow back!");
        } else if (score >= 4) {
            addNews(s, "🌳 Tree planting: useful (" + score + "/10).");
        } else {
            addNews(s, "🌳 Tree planting: wrong species for climate.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFolkDance(GameState s, int wow) {
        if (s.month - s.lastFolkDanceMonth < 2) return ActionResult.fail(s, "Folk dance cooldown 2 months.");
        s.lastFolkDanceMonth = s.month;
        s.folkFestivalsHeld++;
        if (wow >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "💃 Folk dance festival: regional pride explodes.");
        } else if (wow >= 4) {
            addNews(s, "💃 Folk dance festival: warm reception (" + wow + "/10).");
        } else {
            addNews(s, "💃 Folk dance festival: choreography clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkeet(GameState s, int hits) {
        if (s.month - s.lastSkeetMonth < 2) return ActionResult.fail(s, "Skeet cooldown 2 months.");
        s.lastSkeetMonth = s.month;
        if (hits >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🎯 Skeet shooting: clean sweep!");
        } else if (hits >= 2) {
            addNews(s, "🎯 Skeet shooting: " + hits + "/4 clays.");
        } else {
            addNews(s, "🎯 Skeet shooting: every clay landed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEmbroidery(GameState s, int perfect) {
        if (s.month - s.lastEmbroideryMonth < 3) return ActionResult.fail(s, "Embroidery cooldown 3 months.");
        s.lastEmbroideryMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🪡 Embroidery: heirloom-grade — museum interest.");
        } else if (perfect >= 2) {
            addNews(s, "🪡 Embroidery: " + perfect + "/4 panels right.");
        } else {
            addNews(s, "🪡 Embroidery: tangled thread.");
        }
        return ActionResult.ok(s);
    }

    // Round 110 — interactive minigames

    public static ActionResult resolveTrickRiding(GameState s, int clean) {
        if (s.month - s.lastTrickRidingMonth < 3) return ActionResult.fail(s, "Trick riding cooldown 3 months.");
        s.lastTrickRidingMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐎 Trick riding: stadium gasps — flawless routine!");
        } else if (clean >= 2) {
            addNews(s, "🐎 Trick riding: " + clean + "/4 stunts landed.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🐎 Trick riding: fell at the gallop.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLawnBowling(GameState s, int close) {
        if (s.month - s.lastLawnBowlingMonth < 2) return ActionResult.fail(s, "Lawn bowling cooldown 2 months.");
        s.lastLawnBowlingMonth = s.month;
        if (close >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎯 Lawn bowls: hugged the jack every roll.");
        } else if (close >= 2) {
            addNews(s, "🎯 Lawn bowls: " + close + "/4 right shots.");
        } else {
            addNews(s, "🎯 Lawn bowls: wide off the rink.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSalsaCookoff(GameState s, int matches) {
        if (s.month - s.lastSalsaCookoffMonth < 2) return ActionResult.fail(s, "Salsa cook-off cooldown 2 months.");
        s.lastSalsaCookoffMonth = s.month;
        if (matches == 3) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🌶 Salsa cook-off: secret recipe matched!");
        } else if (matches >= 1) {
            s.player().approval = clamp(s.player().approval + matches, 0, 100);
            addNews(s, "🌶 Salsa cook-off: " + matches + "/3 right.");
        } else {
            addNews(s, "🌶 Salsa cook-off: judges spit it out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePearlHarvest(GameState s, int gems) {
        if (s.month - s.lastPearlHarvestMonth < 3) return ActionResult.fail(s, "Pearl harvest cooldown 3 months.");
        s.lastPearlHarvestMonth = s.month;
        s.pearlsHarvested += gems;
        long revenue = gems * 500_000L;
        s.player().treasury += revenue;
        s.fisheryHealth = Math.max(0, s.fisheryHealth - 1);
        if (gems >= 4) {
            addNews(s, "🦪 Pearl harvest: lustrous haul ($" + (revenue / 1000) + "K).");
        } else if (gems >= 2) {
            addNews(s, "🦪 Pearl harvest: " + gems + "/4 quality pearls.");
        } else {
            addNews(s, "🦪 Pearl harvest: oysters mostly empty.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHangGliding(GameState s, int clean) {
        if (s.month - s.lastHangGlidingMonth < 3) return ActionResult.fail(s, "Hang gliding cooldown 3 months.");
        s.lastHangGlidingMonth = s.month;
        if (clean >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🪂 Hang gliding: presidential record!");
        } else if (clean >= 2) {
            addNews(s, "🪂 Hang gliding: " + clean + "/4 right thermal calls.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🪂 Hang gliding: lost in turbulence.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCarouselBuild(GameState s, boolean perfect) {
        if (s.month - s.lastCarouselBuildMonth < 4) return ActionResult.fail(s, "Carousel cooldown 4 months.");
        long cost = 1_800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Carousel costs $1.8M.");
        s.lastCarouselBuildMonth = s.month;
        s.player().treasury -= cost;
        if (perfect) {
            s.carouselsBuilt++;
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦄 Carousel: opens with painted horses spinning!");
        } else {
            addNews(s, "🦄 Carousel: assembled out of order — won't turn.");
        }
        return ActionResult.ok(s);
    }

    // Round 111 — interactive minigames

    public static ActionResult resolveFieldHockey(GameState s, int goals) {
        if (s.month - s.lastFieldHockeyMonth < 2) return ActionResult.fail(s, "Field hockey cooldown 2 months.");
        s.lastFieldHockeyMonth = s.month;
        if (goals >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🏑 Field hockey: " + goals + " goal blitz!");
        } else if (goals >= 2) {
            addNews(s, "🏑 Field hockey: " + goals + " plays connected.");
        } else {
            addNews(s, "🏑 Field hockey: lost the midfield.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSeaShanty(GameState s, int perfect) {
        if (s.month - s.lastSeaShantyMonth < 2) return ActionResult.fail(s, "Sea shanty cooldown 2 months.");
        s.lastSeaShantyMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🎻 Sea shanty: the deck echoes with song.");
        } else if (perfect >= 2) {
            addNews(s, "🎻 Sea shanty: " + perfect + "/4 verses right.");
        } else {
            addNews(s, "🎻 Sea shanty: chorus dropped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStatueCast(GameState s, boolean perfect) {
        if (s.month - s.lastStatueCastMonth < 4) return ActionResult.fail(s, "Statue cast cooldown 4 months.");
        long cost = 2_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Casting costs $2.5M.");
        s.lastStatueCastMonth = s.month;
        s.player().treasury -= cost;
        if (perfect) {
            s.statuesCast++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 2, 0, 100);
            addNews(s, "🗿 Statue cast: bronze shines — a masterwork in metal.");
        } else {
            addNews(s, "🗿 Statue cast: steps out of order — flawed casting.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePhotoSafari(GameState s, int wow) {
        if (s.month - s.lastPhotoSafariMonth < 2) return ActionResult.fail(s, "Photo safari cooldown 2 months.");
        s.lastPhotoSafariMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + wow / 2, 0, 100);
        if (wow >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🦒 Photo safari: National Geographic-grade shots!");
        } else if (wow >= 4) {
            addNews(s, "🦒 Photo safari: nice shots (" + wow + "/10).");
        } else {
            addNews(s, "🦒 Photo safari: mostly empty frames.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRadioDrama(GameState s, int score) {
        if (s.month - s.lastRadioDramaMonth < 2) return ActionResult.fail(s, "Radio drama cooldown 2 months.");
        s.lastRadioDramaMonth = s.month;
        s.radioEpisodes++;
        s.player().approval = clamp(s.player().approval + score / 2, 0, 100);
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎙 Radio drama: audiences glued to the airwaves.");
        } else if (score >= 4) {
            addNews(s, "🎙 Radio drama: episode aired (" + score + "/10).");
        } else {
            addNews(s, "🎙 Radio drama: cast clashed on air.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLacquerBox(GameState s, int perfect) {
        if (s.month - s.lastLacquerBoxMonth < 3) return ActionResult.fail(s, "Lacquer box cooldown 3 months.");
        s.lastLacquerBoxMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🟥 Lacquer box: glossy heirloom — collectors offer in writing.");
        } else if (perfect >= 2) {
            addNews(s, "🟥 Lacquer box: " + perfect + "/4 layers right.");
        } else {
            addNews(s, "🟥 Lacquer box: finish bubbled.");
        }
        return ActionResult.ok(s);
    }

    // Round 112 — interactive minigames

    public static ActionResult resolveSledDog(GameState s, int podium) {
        if (s.month - s.lastSledDogMonth < 3) return ActionResult.fail(s, "Sled dog cooldown 3 months.");
        s.lastSledDogMonth = s.month;
        if (podium >= 4) {
            s.sledDogWins++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐶 Sled dog race won — Iditarod-style triumph!");
        } else if (podium >= 2) {
            addNews(s, "🐶 Sled dog race: " + podium + "/4 strong legs.");
        } else {
            addNews(s, "🐶 Sled dog race: team tangled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMountedArchery(GameState s, int hits) {
        if (s.month - s.lastMountedArcheryMonth < 2) return ActionResult.fail(s, "Mounted archery cooldown 2 months.");
        s.lastMountedArcheryMonth = s.month;
        if (hits >= 4) {
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐎 Mounted archery: all 4 targets pierced!");
        } else if (hits >= 2) {
            addNews(s, "🐎 Mounted archery: " + hits + "/4 hits.");
        } else {
            addNews(s, "🐎 Mounted archery: arrows astray.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBbqSauce(GameState s, int matches) {
        if (s.month - s.lastBbqSauceMonth < 2) return ActionResult.fail(s, "BBQ sauce cooldown 2 months.");
        s.lastBbqSauceMonth = s.month;
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🍖 BBQ sauce: secret blend nailed!");
        } else if (matches >= 1) {
            s.player().approval = clamp(s.player().approval + matches, 0, 100);
            addNews(s, "🍖 BBQ sauce: " + matches + "/3 matches.");
        } else {
            addNews(s, "🍖 BBQ sauce: judges grimace.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkeeBall(GameState s, int hits) {
        if (s.month - s.lastSkeeBallMonth < 2) return ActionResult.fail(s, "Skee ball cooldown 2 months.");
        s.lastSkeeBallMonth = s.month;
        long revenue = hits * 100_000L;
        s.player().treasury += revenue;
        if (hits >= 4) {
            addNews(s, "🎳 Skee ball: every ring hit — tickets cascade.");
        } else if (hits >= 2) {
            addNews(s, "🎳 Skee ball: " + hits + "/4 right rolls.");
        } else {
            addNews(s, "🎳 Skee ball: gutter balls.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSuggestionBox(GameState s, int correct) {
        if (s.month - s.lastSuggestionBoxMonth < 2) return ActionResult.fail(s, "Suggestion box cooldown 2 months.");
        s.lastSuggestionBoxMonth = s.month;
        if (correct >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.electoralIntegrity = clamp(s.electoralIntegrity + 1, 0, 100);
            addNews(s, "🪧 Suggestion box: every right call — citizens applaud.");
        } else if (correct >= 2) {
            addNews(s, "🪧 Suggestion box: " + correct + "/4 right decisions.");
        } else {
            addNews(s, "🪧 Suggestion box: ignored what mattered.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWaxSeal(GameState s, int perfect) {
        if (s.month - s.lastWaxSealMonth < 2) return ActionResult.fail(s, "Wax seal cooldown 2 months.");
        s.lastWaxSealMonth = s.month;
        s.waxSealsCommissioned += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🟪 Wax seals: every impression crisp — chancery proud.");
        } else if (perfect >= 2) {
            addNews(s, "🟪 Wax seals: " + perfect + "/4 right.");
        } else {
            addNews(s, "🟪 Wax seals: smudged & rejected.");
        }
        return ActionResult.ok(s);
    }

    // Round 113 — interactive minigames

    public static ActionResult resolveMosqueRestore(GameState s, int perfect) {
        if (s.month - s.lastMosqueRestoreMonth < 4) return ActionResult.fail(s, "Mosque restoration cooldown 4 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Restoration costs $1.5M.");
        s.lastMosqueRestoreMonth = s.month;
        s.player().treasury -= cost;
        s.mosquesRestored++;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 4, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🕌 Mosque restored — arches gleam with tilework.");
        } else if (perfect >= 2) {
            addNews(s, "🕌 Mosque: " + perfect + "/4 panels right.");
        } else {
            addNews(s, "🕌 Mosque: shoddy patches noted.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSolarSail(GameState s, int perfect) {
        if (s.month - s.lastSolarSailMonth < 4) return ActionResult.fail(s, "Solar sail cooldown 4 months.");
        long cost = 3_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Solar sail test costs $3.5M.");
        s.lastSolarSailMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🚀 Solar sail: sustained orbit — first of its kind!");
        } else if (perfect >= 2) {
            addNews(s, "🚀 Solar sail: " + perfect + "/4 maneuvers clean.");
        } else {
            addNews(s, "🚀 Solar sail: tumbled out of control.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTeaPick(GameState s, int matches) {
        if (s.month - s.lastTeaPickMonth < 2) return ActionResult.fail(s, "Tea pick cooldown 2 months.");
        s.lastTeaPickMonth = s.month;
        long revenue = matches * 400_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🍃 Tea plantation: prestige grade matched ($" + (revenue / 1000) + "K)!");
        } else if (matches >= 1) {
            addNews(s, "🍃 Tea plantation: " + matches + "/3 right ($" + (revenue / 1000) + "K).");
        } else {
            addNews(s, "🍃 Tea plantation: bitter blend.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAerialAcro(GameState s, int clean) {
        if (s.month - s.lastAerialAcroMonth < 3) return ActionResult.fail(s, "Aerial acrobatics cooldown 3 months.");
        s.lastAerialAcroMonth = s.month;
        if (clean >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🤸 Aerial troupe: flying flawless — crowd gasps!");
        } else if (clean >= 2) {
            addNews(s, "🤸 Aerial troupe: " + clean + "/4 stunts right.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🤸 Aerial troupe: missed grip.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePitStop(GameState s, int perfect) {
        if (s.month - s.lastPitStopMonth < 3) return ActionResult.fail(s, "Pit stop cooldown 3 months.");
        s.lastPitStopMonth = s.month;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🏎 Pit stop: under 4 seconds — record!");
        } else if (perfect >= 2) {
            addNews(s, "🏎 Pit stop: " + perfect + "/4 right stops.");
        } else {
            addNews(s, "🏎 Pit stop: dropped a lug nut.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMarbleQuarry(GameState s, int perfect) {
        if (s.month - s.lastMarbleQuarryMonth < 3) return ActionResult.fail(s, "Marble quarry cooldown 3 months.");
        s.lastMarbleQuarryMonth = s.month;
        s.marbleBlocksQuarried += perfect;
        long revenue = perfect * 350_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 2, 0, 100);
            addNews(s, "🪨 Marble quarry: 4 perfect blocks — sculptors call!");
        } else if (perfect >= 2) {
            addNews(s, "🪨 Marble quarry: " + perfect + "/4 clean blocks.");
        } else {
            addNews(s, "🪨 Marble quarry: cracked the seam.");
        }
        return ActionResult.ok(s);
    }

    // Round 114 — interactive minigames

    public static ActionResult resolveSeaLion(GameState s, int wow) {
        if (s.month - s.lastSeaLionMonth < 2) return ActionResult.fail(s, "Sea lion show cooldown 2 months.");
        s.lastSeaLionMonth = s.month;
        s.player().approval = clamp(s.player().approval + wow / 2, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + wow / 2, 0, 100);
        if (wow >= 4) {
            addNews(s, "🐬 Sea lion show: barks and balance dazzle the crowd.");
        } else if (wow >= 2) {
            addNews(s, "🐬 Sea lion show: " + wow + "/4 tricks landed.");
        } else {
            addNews(s, "🐬 Sea lion show: trainer drenched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGardenTea(GameState s, int harmony) {
        if (s.month - s.lastGardenTeaMonth < 3) return ActionResult.fail(s, "Garden tea house cooldown 3 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Tea house costs $1.2M.");
        s.lastGardenTeaMonth = s.month;
        s.player().treasury -= cost;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🛕 Garden tea house: serene perfection.");
        } else if (harmony >= 4) {
            addNews(s, "🛕 Garden tea house: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "🛕 Garden tea house: visual clutter.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCustoms(GameState s, int correct) {
        if (s.month - s.lastCustomsMonth < 2) return ActionResult.fail(s, "Customs cooldown 2 months.");
        s.lastCustomsMonth = s.month;
        long revenue = correct * 300_000L;
        s.player().treasury += revenue;
        if (correct >= 4) {
            s.crimeRate = Math.max(0, s.crimeRate - 2);
            addNews(s, "🚛 Customs: every caravan handled right ($" + (revenue / 1000) + "K).");
        } else if (correct >= 2) {
            addNews(s, "🚛 Customs: " + correct + "/4 right ($" + (revenue / 1000) + "K).");
        } else {
            addNews(s, "🚛 Customs: smugglers slipped through.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCliffDive(GameState s, int perfect) {
        if (s.month - s.lastCliffDiveMonth < 3) return ActionResult.fail(s, "Cliff dive cooldown 3 months.");
        s.lastCliffDiveMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪂 Cliff diving: 10/10 splashes!");
        } else if (perfect >= 2) {
            addNews(s, "🪂 Cliff diving: " + perfect + "/4 clean entries.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🪂 Cliff diving: belly-flop on national TV.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveJadeCarving(GameState s, int perfect) {
        if (s.month - s.lastJadeCarvingMonth < 3) return ActionResult.fail(s, "Jade carving cooldown 3 months.");
        s.lastJadeCarvingMonth = s.month;
        if (perfect >= 4) {
            s.jadeArtifacts++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🪨 Jade carving: collectors offer in writing!");
        } else if (perfect >= 2) {
            addNews(s, "🪨 Jade carving: " + perfect + "/4 right cuts.");
        } else {
            addNews(s, "🪨 Jade carving: stone chipped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBeerHall(GameState s, int score) {
        if (s.month - s.lastBeerHallMonth < 2) return ActionResult.fail(s, "Beer hall cooldown 2 months.");
        long cost = 700_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Beer hall costs $0.7M.");
        s.lastBeerHallMonth = s.month;
        s.player().treasury -= cost;
        s.beerHallsOpened++;
        long revenue = score * 350_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🍻 Beer hall: lines around the block ($" + (revenue / 1000) + "K)!");
        } else if (score >= 4) {
            addNews(s, "🍻 Beer hall: decent custom (" + score + "/10).");
        } else {
            addNews(s, "🍻 Beer hall: tap lines clashed.");
        }
        return ActionResult.ok(s);
    }

    // Round 115 — interactive minigames

    public static ActionResult resolveSubwayBuild(GameState s, int ridership) {
        if (s.month - s.lastSubwayBuildMonth < 5) return ActionResult.fail(s, "Subway build cooldown 5 months.");
        long cost = 4_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Subway costs $4.5M.");
        s.lastSubwayBuildMonth = s.month;
        s.player().treasury -= cost;
        s.subwayLinesBuilt++;
        s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 2, 0, 100);
        if (ridership >= 8) {
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🚇 Subway: packed cars — commute revolutionized!");
        } else if (ridership >= 4) {
            addNews(s, "🚇 Subway: useful (" + ridership + "/10).");
        } else {
            addNews(s, "🚇 Subway: empty trains.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHorseWhisperer(GameState s, int calmed) {
        if (s.month - s.lastHorseWhispererMonth < 2) return ActionResult.fail(s, "Horse whisperer cooldown 2 months.");
        s.lastHorseWhispererMonth = s.month;
        if (calmed >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🐎 Horse whisperer: every wild one calmed.");
        } else if (calmed >= 2) {
            addNews(s, "🐎 Horse whisperer: " + calmed + "/4 calmed.");
        } else {
            addNews(s, "🐎 Horse whisperer: bucked off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHeliRescue(GameState s, int saved) {
        if (s.month - s.lastHeliRescueMonth < 3) return ActionResult.fail(s, "Heli rescue cooldown 3 months.");
        s.lastHeliRescueMonth = s.month;
        if (saved >= 4) {
            s.player().approval = clamp(s.player().approval + 5, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🚁 Heli rescue: all 4 saved — heroes of the air.");
        } else if (saved >= 2) {
            addNews(s, "🚁 Heli rescue: " + saved + "/4 saved.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 3);
            addNews(s, "🚁 Heli rescue: tragic outcome.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTurtleNesting(GameState s, int hatched) {
        if (s.month - s.lastTurtleNestingMonth < 3) return ActionResult.fail(s, "Turtle nesting cooldown 3 months.");
        s.lastTurtleNestingMonth = s.month;
        s.biodiversityIndex = clamp(s.biodiversityIndex + hatched, 0, 100);
        if (hatched >= 4) {
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🐢 Turtle nests: every clutch made it to sea!");
        } else if (hatched >= 2) {
            addNews(s, "🐢 Turtle nests: " + hatched + "/4 patrols saved clutches.");
        } else {
            addNews(s, "🐢 Turtle nests: poachers and tides won.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFashionWeek(GameState s, int wow) {
        if (s.month - s.lastFashionWeekMonth < 3) return ActionResult.fail(s, "Fashion week cooldown 3 months.");
        long cost = 1_500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Fashion week costs $1.5M.");
        s.lastFashionWeekMonth = s.month;
        s.player().treasury -= cost;
        s.fashionWeekSeasons++;
        if (wow >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "👗 Fashion week: collections sell out front row.");
        } else if (wow >= 4) {
            addNews(s, "👗 Fashion week: solid season (" + wow + "/10).");
        } else {
            addNews(s, "👗 Fashion week: critics meh.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePolkaBand(GameState s, int perfect) {
        if (s.month - s.lastPolkaBandMonth < 2) return ActionResult.fail(s, "Polka band cooldown 2 months.");
        s.lastPolkaBandMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🪗 Polka band: dance floor packed — every number lands.");
        } else if (perfect >= 2) {
            addNews(s, "🪗 Polka band: " + perfect + "/4 right calls.");
        } else {
            addNews(s, "🪗 Polka band: dancers tripped over the tempo.");
        }
        return ActionResult.ok(s);
    }

    // Round 116 — interactive minigames

    public static ActionResult resolveKnifeThrowing(GameState s, int hits) {
        if (s.month - s.lastKnifeThrowingMonth < 2) return ActionResult.fail(s, "Knife throwing cooldown 2 months.");
        s.lastKnifeThrowingMonth = s.month;
        if (hits >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🔪 Knife throwing: every blade sticks!");
        } else if (hits >= 2) {
            addNews(s, "🔪 Knife throwing: " + hits + "/4 hits.");
        } else {
            addNews(s, "🔪 Knife throwing: blades bounced off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFoxHunt(GameState s, int correct) {
        if (s.month - s.lastFoxHuntMonth < 3) return ActionResult.fail(s, "Fox hunt cooldown 3 months.");
        s.lastFoxHuntMonth = s.month;
        if (correct >= 4) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦊 Fox hunt: hounds in perfect chorus.");
        } else if (correct >= 2) {
            addNews(s, "🦊 Fox hunt: " + correct + "/4 right calls.");
        } else {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🦊 Fox hunt: fox escaped — conservationists cheer.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTrebuchet(GameState s, int hits) {
        if (s.month - s.lastTrebuchetMonth < 3) return ActionResult.fail(s, "Trebuchet cooldown 3 months.");
        s.lastTrebuchetMonth = s.month;
        if (hits >= 4) {
            s.player().military = clamp(s.player().military + 2, 0, 100);
            addNews(s, "🪖 Trebuchet range: all targets demolished.");
        } else if (hits >= 2) {
            addNews(s, "🪖 Trebuchet range: " + hits + "/4 hits.");
        } else {
            addNews(s, "🪖 Trebuchet range: counterweight stuck.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLotusPond(GameState s, int harmony) {
        if (s.month - s.lastLotusPondMonth < 3) return ActionResult.fail(s, "Lotus pond cooldown 3 months.");
        long cost = 600_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Lotus pond costs $0.6M.");
        s.lastLotusPondMonth = s.month;
        s.player().treasury -= cost;
        s.lotusPondsLaid++;
        s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
        if (harmony >= 8) {
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🪷 Lotus pond: blossoms of seven colors.");
        } else if (harmony >= 4) {
            addNews(s, "🪷 Lotus pond: serene (" + harmony + "/10).");
        } else {
            addNews(s, "🪷 Lotus pond: choked with algae.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDragonDance(GameState s, int perfect) {
        if (s.month - s.lastDragonDanceMonth < 2) return ActionResult.fail(s, "Dragon dance cooldown 2 months.");
        s.lastDragonDanceMonth = s.month;
        if (perfect >= 4) {
            s.dragonDanceTroupes++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🐉 Dragon dance: serpent coils — crowd roars.");
        } else if (perfect >= 2) {
            addNews(s, "🐉 Dragon dance: " + perfect + "/4 sections in time.");
        } else {
            addNews(s, "🐉 Dragon dance: tangled mid-procession.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveIronChef(GameState s, int matches) {
        if (s.month - s.lastIronChefMonth < 2) return ActionResult.fail(s, "Iron chef cooldown 2 months.");
        s.lastIronChefMonth = s.month;
        if (matches == 3) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            addNews(s, "🍳 Iron chef: theme nailed — judges award perfect score!");
        } else if (matches >= 1) {
            s.player().approval = clamp(s.player().approval + matches, 0, 100);
            addNews(s, "🍳 Iron chef: " + matches + "/3 right.");
        } else {
            addNews(s, "🍳 Iron chef: dish wholly off-theme.");
        }
        return ActionResult.ok(s);
    }

    // Round 117 — interactive minigames

    public static ActionResult resolveDrumCircle(GameState s, int perfect) {
        if (s.month - s.lastDrumCircleMonth < 2) return ActionResult.fail(s, "Drum circle cooldown 2 months.");
        s.lastDrumCircleMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🥁 Drum circle: rhythm grips the city!");
        } else if (perfect >= 2) {
            addNews(s, "🥁 Drum circle: " + perfect + "/4 beats right.");
        } else {
            addNews(s, "🥁 Drum circle: rhythm fell apart.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBridgeEng(GameState s, int perfect) {
        if (s.month - s.lastBridgeEngMonth < 4) return ActionResult.fail(s, "Bridge build cooldown 4 months.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Bridge costs $3M.");
        s.lastBridgeEngMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.bridgesBuilt++;
            s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 3, 0, 100);
            s.industrialIndex = clamp(s.industrialIndex + 2, 0, 100);
            addNews(s, "🏗 Bridge: opens to traffic — commute time slashed.");
        } else if (perfect >= 2) {
            addNews(s, "🏗 Bridge: " + perfect + "/4 phases clean.");
        } else {
            addNews(s, "🏗 Bridge: pylons sinking — rework needed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCatCafe(GameState s, int charm) {
        if (s.month - s.lastCatCafeMonth < 3) return ActionResult.fail(s, "Cat café cooldown 3 months.");
        long cost = 500_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Cat café costs $0.5M.");
        s.lastCatCafeMonth = s.month;
        s.player().treasury -= cost;
        s.catCafesOpened++;
        long revenue = charm * 200_000L;
        s.player().treasury += revenue;
        if (charm >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🐱 Cat café: viral on social media — purr-fect.");
        } else if (charm >= 4) {
            addNews(s, "🐱 Cat café: cozy crowd (" + charm + "/10).");
        } else {
            addNews(s, "🐱 Cat café: cats hissing — patrons left.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFunicular(GameState s, int perfect) {
        if (s.month - s.lastFunicularMonth < 3) return ActionResult.fail(s, "Funicular cooldown 3 months.");
        s.lastFunicularMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + perfect, 0, 100);
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚞 Funicular: hilltop access opens — sunset rides sell out.");
        } else if (perfect >= 2) {
            addNews(s, "🚞 Funicular: " + perfect + "/4 smooth sections.");
        } else {
            addNews(s, "🚞 Funicular: stalled on incline.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkyLantern(GameState s, int perfect) {
        if (s.month - s.lastSkyLanternMonth < 2) return ActionResult.fail(s, "Sky lantern cooldown 2 months.");
        s.lastSkyLanternMonth = s.month;
        if (perfect >= 4) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🏮 Sky lanterns: thousands rise as one — breathtaking.");
        } else if (perfect >= 2) {
            addNews(s, "🏮 Sky lanterns: " + perfect + "/4 right launches.");
        } else {
            addNews(s, "🏮 Sky lanterns: half caught fire on launch.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDiscGolf(GameState s, int birdies) {
        if (s.month - s.lastDiscGolfMonth < 2) return ActionResult.fail(s, "Disc golf cooldown 2 months.");
        s.lastDiscGolfMonth = s.month;
        if (birdies >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
            addNews(s, "🥏 Disc golf: every hole a birdie — course record!");
        } else if (birdies >= 2) {
            addNews(s, "🥏 Disc golf: " + birdies + "/4 birdies.");
        } else {
            addNews(s, "🥏 Disc golf: every disc in the rough.");
        }
        return ActionResult.ok(s);
    }

    // Round 118 — interactive minigames

    public static ActionResult resolveJoust(GameState s, int wins) {
        if (s.month - s.lastJoustMonth < 3) return ActionResult.fail(s, "Joust cooldown 3 months.");
        s.lastJoustMonth = s.month;
        if (wins >= 2) {
            s.joustsWon++;
            s.player().approval = clamp(s.player().approval + 4, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            addNews(s, "🪖 Royal Joust: champion " + wins + "/3 — squires rush forward.");
        } else if (wins == 1) {
            addNews(s, "🪖 Royal Joust: 1/3 — bruised but standing.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🪖 Royal Joust: unhorsed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveApothecary(GameState s, int matches) {
        if (s.month - s.lastApothecaryMonth < 2) return ActionResult.fail(s, "Apothecary cooldown 2 months.");
        s.lastApothecaryMonth = s.month;
        if (matches == 3) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 3, 0, 100);
            addNews(s, "🌿 Apothecary: cure brewed perfectly!");
        } else if (matches >= 1) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + matches, 0, 100);
            addNews(s, "🌿 Apothecary: " + matches + "/3 herbs right.");
        } else {
            addNews(s, "🌿 Apothecary: brew turned bitter.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSpiceMarket(GameState s, int correct) {
        if (s.month - s.lastSpiceMarketMonth < 2) return ActionResult.fail(s, "Spice market cooldown 2 months.");
        s.lastSpiceMarketMonth = s.month;
        long savings = correct * 300_000L;
        s.player().treasury += savings;
        if (correct >= 4) {
            addNews(s, "🌶 Spice market: every haggle won ($" + (savings / 1000) + "K).");
        } else if (correct >= 2) {
            addNews(s, "🌶 Spice market: " + correct + "/4 right ($" + (savings / 1000) + "K).");
        } else {
            addNews(s, "🌶 Spice market: paid tourist prices.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLunarRover(GameState s, int perfect) {
        if (s.month - s.lastLunarRoverMonth < 4) return ActionResult.fail(s, "Lunar rover cooldown 4 months.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Rover mission costs $3M.");
        s.lastLunarRoverMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "🚀 Lunar rover: clean traverse — historic imagery!");
        } else if (perfect >= 2) {
            addNews(s, "🚀 Lunar rover: " + perfect + "/4 maneuvers right.");
        } else {
            addNews(s, "🚀 Lunar rover: stuck in regolith.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMariachi(GameState s, int perfect) {
        if (s.month - s.lastMariachiMonth < 2) return ActionResult.fail(s, "Mariachi cooldown 2 months.");
        s.lastMariachiMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🪗 Mariachi: rooftops alive with brass!");
        } else if (perfect >= 2) {
            addNews(s, "🪗 Mariachi: " + perfect + "/4 right cues.");
        } else {
            addNews(s, "🪗 Mariachi: out of tune.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWaxMuseum(GameState s, int score) {
        if (s.month - s.lastWaxMuseumMonth < 4) return ActionResult.fail(s, "Wax museum cooldown 4 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Wax museum costs $1.2M.");
        s.lastWaxMuseumMonth = s.month;
        s.player().treasury -= cost;
        s.waxFiguresMolded += 3;
        s.tourismLevel = clamp(s.tourismLevel + score / 2, 0, 100);
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🕴 Wax museum: tourists pose for selfies.");
        } else if (score >= 4) {
            addNews(s, "🕴 Wax museum: pleasant exhibit (" + score + "/10).");
        } else {
            addNews(s, "🕴 Wax museum: figures uncanny.");
        }
        return ActionResult.ok(s);
    }

    // Round 119 — interactive minigames

    public static ActionResult resolveSnowFort(GameState s, int wins) {
        if (s.month - s.lastSnowFortMonth < 2) return ActionResult.fail(s, "Snow fort cooldown 2 months.");
        s.lastSnowFortMonth = s.month;
        if (wins >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "❄ Snow fort: enemy fortress overrun — kids hail you king of winter!");
        } else if (wins >= 2) {
            addNews(s, "❄ Snow fort: " + wins + "/4 sallies won.");
        } else {
            addNews(s, "❄ Snow fort: pelted into surrender.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSnakeCharmer(GameState s, int perfect) {
        if (s.month - s.lastSnakeCharmerMonth < 3) return ActionResult.fail(s, "Snake charmer cooldown 3 months.");
        s.lastSnakeCharmerMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🐍 Snake charmer: cobras sway in unison — tourists gawk.");
        } else if (perfect >= 2) {
            addNews(s, "🐍 Snake charmer: " + perfect + "/4 tunes right.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🐍 Snake charmer: bitten on national TV.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWindFarm(GameState s, int output) {
        if (s.month - s.lastWindFarmMonth < 4) return ActionResult.fail(s, "Wind farm cooldown 4 months.");
        long cost = 3_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Wind farm costs $3M.");
        s.lastWindFarmMonth = s.month;
        s.player().treasury -= cost;
        s.windFarmsBuilt++;
        s.renewableShare = clamp(s.renewableShare + output, 0, 100);
        if (output >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🌬 Wind farm: turbines hum — grid greener.");
        } else if (output >= 4) {
            addNews(s, "🌬 Wind farm: useful capacity (" + output + "/10).");
        } else {
            addNews(s, "🌬 Wind farm: low-wind sites disappoint.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveReefRestore(GameState s, int health) {
        if (s.month - s.lastReefRestoreMonth < 3) return ActionResult.fail(s, "Reef cooldown 3 months.");
        long cost = 900_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Reef restore costs $0.9M.");
        s.lastReefRestoreMonth = s.month;
        s.player().treasury -= cost;
        s.biodiversityIndex = clamp(s.biodiversityIndex + health, 0, 100);
        s.fisheryHealth = clamp(s.fisheryHealth + health / 2, 0, 100);
        if (health >= 8) {
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🪸 Reef restored — divers flock back.");
        } else if (health >= 4) {
            addNews(s, "🪸 Reef: useful improvement (" + health + "/10).");
        } else {
            addNews(s, "🪸 Reef: clashing species starved the polyps.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePastaMaster(GameState s, int matches) {
        if (s.month - s.lastPastaMasterMonth < 2) return ActionResult.fail(s, "Pasta master cooldown 2 months.");
        s.lastPastaMasterMonth = s.month;
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🍝 Pasta master: tonight's secret nailed!");
        } else if (matches >= 1) {
            s.player().approval = clamp(s.player().approval + matches, 0, 100);
            addNews(s, "🍝 Pasta master: " + matches + "/3 right.");
        } else {
            addNews(s, "🍝 Pasta master: ALL wrong sauces.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChocolateFactory(GameState s, int score) {
        if (s.month - s.lastChocolateFactoryMonth < 2) return ActionResult.fail(s, "Chocolate factory cooldown 2 months.");
        long cost = 400_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Chocolate batch costs $0.4M.");
        s.lastChocolateFactoryMonth = s.month;
        s.player().treasury -= cost;
        s.chocolateBatches++;
        long revenue = score * 200_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🍫 Chocolate factory: box flies off shelves ($" + (revenue / 1000) + "K)!");
        } else if (score >= 4) {
            addNews(s, "🍫 Chocolate factory: decent (" + score + "/10).");
        } else {
            addNews(s, "🍫 Chocolate factory: weird flavor mix.");
        }
        return ActionResult.ok(s);
    }

    // Round 120 — interactive minigames

    public static ActionResult resolveDroneDelivery(GameState s, int delivered) {
        if (s.month - s.lastDroneDeliveryMonth < 2) return ActionResult.fail(s, "Drone delivery cooldown 2 months.");
        s.lastDroneDeliveryMonth = s.month;
        long revenue = delivered * 250_000L;
        s.player().treasury += revenue;
        if (delivered >= 4) {
            s.automationLevel = Math.min(3, s.automationLevel + 1);
            addNews(s, "🛸 Drone delivery: all packages on time ($" + (revenue / 1000) + "K).");
        } else if (delivered >= 2) {
            addNews(s, "🛸 Drone delivery: " + delivered + "/4 on time.");
        } else {
            addNews(s, "🛸 Drone delivery: lost packages.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBirdwatching(GameState s, int harmony) {
        if (s.month - s.lastBirdwatchingMonth < 2) return ActionResult.fail(s, "Birdwatching cooldown 2 months.");
        s.lastBirdwatchingMonth = s.month;
        s.biodiversityIndex = clamp(s.biodiversityIndex + harmony / 2, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            addNews(s, "🐦 Birdwatching trail: rare sightings — ornithologists rejoice.");
        } else if (harmony >= 4) {
            addNews(s, "🐦 Birdwatching trail: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "🐦 Birdwatching trail: bird species clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePublicLibrary(GameState s, int score) {
        if (s.month - s.lastPublicLibraryMonth < 4) return ActionResult.fail(s, "Library cooldown 4 months.");
        long cost = 2_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Library wing costs $2M.");
        s.lastPublicLibraryMonth = s.month;
        s.player().treasury -= cost;
        s.libraryWingsOpened += 3;
        s.universityCount = Math.min(5, s.universityCount + (score >= 8 ? 1 : 0));
        if (score >= 8) {
            s.reputationIndex = clamp(s.reputationIndex + 3, 0, 100);
            addNews(s, "📚 Public Library: scholars and children both fill the halls.");
        } else if (score >= 4) {
            addNews(s, "📚 Public Library: useful (" + score + "/10).");
        } else {
            addNews(s, "📚 Public Library: wings mismatched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveNavalAcademy(GameState s, int perfect) {
        if (s.month - s.lastNavalAcademyMonth < 3) return ActionResult.fail(s, "Naval academy cooldown 3 months.");
        s.lastNavalAcademyMonth = s.month;
        s.navalCadetsTrained += perfect;
        if (perfect >= 4) {
            s.player().military = clamp(s.player().military + 3, 0, 100);
            addNews(s, "⚓ Naval Academy: cadets pass all 4 drills — fleet stronger.");
        } else if (perfect >= 2) {
            addNews(s, "⚓ Naval Academy: " + perfect + "/4 drills clean.");
        } else {
            addNews(s, "⚓ Naval Academy: trainee cohort weak.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLighthouseWatch(GameState s, int perfect) {
        if (s.month - s.lastLighthouseWatchMonth < 2) return ActionResult.fail(s, "Lighthouse watch cooldown 2 months.");
        s.lastLighthouseWatchMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛕 Lighthouse watch: every ship guided safely.");
        } else if (perfect >= 2) {
            addNews(s, "🛕 Lighthouse watch: " + perfect + "/4 right calls.");
        } else {
            addNews(s, "🛕 Lighthouse watch: a vessel ran aground.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoffeeTasting(GameState s, int perfect) {
        if (s.month - s.lastCoffeeTastingMonth < 2) return ActionResult.fail(s, "Coffee tasting cooldown 2 months.");
        s.lastCoffeeTastingMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "☕ Coffee tasting: perfect palate — Q-graders impressed.");
        } else if (perfect >= 2) {
            addNews(s, "☕ Coffee tasting: " + perfect + "/4 right.");
        } else {
            addNews(s, "☕ Coffee tasting: bitter spittoon.");
        }
        return ActionResult.ok(s);
    }

    // Round 121 — interactive minigames

    public static ActionResult resolveCampingTrip(GameState s, int comfort) {
        if (s.month - s.lastCampingTripMonth < 2) return ActionResult.fail(s, "Camping trip cooldown 2 months.");
        s.lastCampingTripMonth = s.month;
        s.player().approval = clamp(s.player().approval + comfort / 2, 0, 100);
        s.tourismLevel = clamp(s.tourismLevel + comfort / 2, 0, 100);
        if (comfort >= 8) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
            addNews(s, "⛺ Camping trip: presidential gallivant — outdoors industry happy.");
        } else if (comfort >= 4) {
            addNews(s, "⛺ Camping trip: pleasant (" + comfort + "/10).");
        } else {
            addNews(s, "⛺ Camping trip: forgot the tent stakes.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWeddingOfficiant(GameState s, boolean perfect) {
        if (s.month - s.lastWeddingOfficiantMonth < 2) return ActionResult.fail(s, "Wedding officiant cooldown 2 months.");
        s.lastWeddingOfficiantMonth = s.month;
        if (perfect) {
            s.weddingsOfficiated++;
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "💒 Wedding officiated flawlessly — heart-warming photos.");
        } else {
            addNews(s, "💒 Wedding: rite out of order — awkward video clip.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGymRoutine(GameState s, int perfect) {
        if (s.month - s.lastGymRoutineMonth < 3) return ActionResult.fail(s, "Gymnastics cooldown 3 months.");
        s.lastGymRoutineMonth = s.month;
        if (perfect >= 4) {
            s.nationalPride = clamp(s.nationalPride + 3, 0, 100);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🤸 Gymnastics: all-around gold!");
        } else if (perfect >= 2) {
            addNews(s, "🤸 Gymnastics: " + perfect + "/4 elements right.");
        } else {
            addNews(s, "🤸 Gymnastics: stuck the landings poorly.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTelegraph(GameState s, int perfect) {
        if (s.month - s.lastTelegraphMonth < 2) return ActionResult.fail(s, "Telegraph cooldown 2 months.");
        s.lastTelegraphMonth = s.month;
        if (perfect >= 4) {
            s.cyberDefense = clamp(s.cyberDefense + 2, 0, 100);
            addNews(s, "📡 Telegraph: all 4 messages right — chancery hums.");
        } else if (perfect >= 2) {
            addNews(s, "📡 Telegraph: " + perfect + "/4 right keys.");
        } else {
            addNews(s, "📡 Telegraph: gibberish on the wire.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePretzelVendor(GameState s, int score) {
        if (s.month - s.lastPretzelVendorMonth < 2) return ActionResult.fail(s, "Pretzel cart cooldown 2 months.");
        s.lastPretzelVendorMonth = s.month;
        long revenue = score * 150_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥨 Pretzel cart: lines down the street ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥨 Pretzel cart: useful day (" + score + "/10).");
        } else {
            addNews(s, "🥨 Pretzel cart: stale toppings.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDiorama(GameState s, int perfect) {
        if (s.month - s.lastDioramaMonth < 3) return ActionResult.fail(s, "Diorama cooldown 3 months.");
        s.lastDioramaMonth = s.month;
        if (perfect >= 4) {
            s.dioramasBuilt++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🏰 Diorama: minute detail — museum centerpiece.");
        } else if (perfect >= 2) {
            addNews(s, "🏰 Diorama: " + perfect + "/4 layers right.");
        } else {
            addNews(s, "🏰 Diorama: paint smudged.");
        }
        return ActionResult.ok(s);
    }

    // Round 122 — interactive minigames

    public static ActionResult resolveFlorist(GameState s, int harmony) {
        if (s.month - s.lastFloristMonth < 2) return ActionResult.fail(s, "Florist cooldown 2 months.");
        s.lastFloristMonth = s.month;
        s.floristBouquets++;
        long revenue = harmony * 100_000L;
        s.player().treasury += revenue;
        if (harmony >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "💐 Florist workshop: bouquets fly off the shelves.");
        } else if (harmony >= 4) {
            addNews(s, "💐 Florist workshop: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "💐 Florist workshop: arrangements clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoachman(GameState s, int perfect) {
        if (s.month - s.lastCoachmanMonth < 2) return ActionResult.fail(s, "Coachman cooldown 2 months.");
        s.lastCoachmanMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🐎 Coachman: smooth as silk — passengers thank you.");
        } else if (perfect >= 2) {
            addNews(s, "🐎 Coachman: " + perfect + "/4 right turns.");
        } else {
            addNews(s, "🐎 Coachman: bumped the noble's hat off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWatercolor(GameState s, int perfect) {
        if (s.month - s.lastWatercolorMonth < 2) return ActionResult.fail(s, "Watercolor cooldown 2 months.");
        s.lastWatercolorMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎨 Watercolor: painting framed for the palace.");
        } else if (perfect >= 2) {
            addNews(s, "🎨 Watercolor: " + perfect + "/4 washes right.");
        } else {
            addNews(s, "🎨 Watercolor: paper buckled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFlyTying(GameState s, int perfect) {
        if (s.month - s.lastFlyTyingMonth < 2) return ActionResult.fail(s, "Fly-tying cooldown 2 months.");
        s.lastFlyTyingMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            s.fisheryHealth = clamp(s.fisheryHealth + 1, 0, 100);
            addNews(s, "🎣 Fly-tying tournament: best tiers in the kingdom.");
        } else if (perfect >= 2) {
            addNews(s, "🎣 Fly-tying: " + perfect + "/4 right ties.");
        } else {
            addNews(s, "🎣 Fly-tying: every fly unraveled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEngineerApp(GameState s, int perfect) {
        if (s.month - s.lastEngineerAppMonth < 3) return ActionResult.fail(s, "Engineer apprentice cooldown 3 months.");
        s.lastEngineerAppMonth = s.month;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 2, 0, 100);
            s.automationLevel = Math.min(3, s.automationLevel + 1);
            addNews(s, "🚂 Engineer apprentice: factories run smoother.");
        } else if (perfect >= 2) {
            addNews(s, "🚂 Engineer apprentice: " + perfect + "/4 tasks right.");
        } else {
            addNews(s, "🚂 Engineer apprentice: machine seized.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDroneSquad(GameState s, int perfect) {
        if (s.month - s.lastDroneSquadMonth < 3) return ActionResult.fail(s, "Drone squad cooldown 3 months.");
        s.lastDroneSquadMonth = s.month;
        s.droneSquadOps++;
        if (perfect >= 4) {
            s.player().military = clamp(s.player().military + 2, 0, 100);
            s.cyberDefense = clamp(s.cyberDefense + 1, 0, 100);
            addNews(s, "🛩 Drone squad: every op successful — air dominance!");
        } else if (perfect >= 2) {
            addNews(s, "🛩 Drone squad: " + perfect + "/4 ops succeeded.");
        } else {
            addNews(s, "🛩 Drone squad: links jammed mid-mission.");
        }
        return ActionResult.ok(s);
    }

    // Round 123 — interactive minigames

    public static ActionResult resolveGameNight(GameState s, int fun) {
        if (s.month - s.lastGameNightMonth < 2) return ActionResult.fail(s, "Game night cooldown 2 months.");
        s.lastGameNightMonth = s.month;
        s.gameNightsHosted++;
        s.player().approval = clamp(s.player().approval + fun / 2, 0, 100);
        if (fun >= 8) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
            addNews(s, "🎲 Game night: family hits — board games trend nationwide.");
        } else if (fun >= 4) {
            addNews(s, "🎲 Game night: enjoyable (" + fun + "/10).");
        } else {
            addNews(s, "🎲 Game night: arguments broke out.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveConfessional(GameState s, int correct) {
        if (s.month - s.lastConfessionalMonth < 3) return ActionResult.fail(s, "Confessional cooldown 3 months.");
        s.lastConfessionalMonth = s.month;
        if (correct >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 3, 0, 100);
            addNews(s, "🛕 Confessional: souls eased — clergy beam.");
        } else if (correct >= 2) {
            addNews(s, "🛕 Confessional: " + correct + "/4 right counsel.");
        } else {
            s.religiousHarmony = Math.max(0, s.religiousHarmony - 2);
            addNews(s, "🛕 Confessional: parishioners feel judged.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOtterPup(GameState s, int score) {
        if (s.month - s.lastOtterPupMonth < 3) return ActionResult.fail(s, "Otter pup cooldown 3 months.");
        s.lastOtterPupMonth = s.month;
        s.biodiversityIndex = clamp(s.biodiversityIndex + score / 2, 0, 100);
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦦 Otter pup adoption: viral videos — donations pour in.");
        } else if (score >= 4) {
            addNews(s, "🦦 Otter pup adoption: pleasant (" + score + "/10).");
        } else {
            addNews(s, "🦦 Otter pup adoption: pups didn't bond.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChimneySweep(GameState s, int perfect) {
        if (s.month - s.lastChimneySweepMonth < 2) return ActionResult.fail(s, "Chimney sweep cooldown 2 months.");
        s.lastChimneySweepMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            addNews(s, "🏚 Chimney sweep: every flue clean — winter fires safe.");
        } else if (perfect >= 2) {
            addNews(s, "🏚 Chimney sweep: " + perfect + "/4 clean.");
        } else {
            addNews(s, "🏚 Chimney sweep: house caught smoke.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBagpipe(GameState s, int perfect) {
        if (s.month - s.lastBagpipeMonth < 2) return ActionResult.fail(s, "Bagpipe cooldown 2 months.");
        s.lastBagpipeMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🎻 Bagpipe player: every reel proud — clans approve.");
        } else if (perfect >= 2) {
            addNews(s, "🎻 Bagpipe player: " + perfect + "/4 reels right.");
        } else {
            addNews(s, "🎻 Bagpipe player: drones off-key.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHatMaker(GameState s, int score) {
        if (s.month - s.lastHatMakerMonth < 2) return ActionResult.fail(s, "Hat maker cooldown 2 months.");
        s.lastHatMakerMonth = s.month;
        s.hatsmadeBatches++;
        long revenue = score * 200_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎩 Hat maker: every hat sells ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🎩 Hat maker: decent line (" + score + "/10).");
        } else {
            addNews(s, "🎩 Hat maker: styles clashed.");
        }
        return ActionResult.ok(s);
    }

    // Round 124 — interactive minigames

    public static ActionResult resolvePostalSort(GameState s, int correct) {
        if (s.month - s.lastPostalSortMonth < 2) return ActionResult.fail(s, "Postal sort cooldown 2 months.");
        s.lastPostalSortMonth = s.month;
        long revenue = correct * 150_000L;
        s.player().treasury += revenue;
        if (correct >= 4) {
            addNews(s, "📮 Postal sort: every letter routed right ($" + (revenue / 1000) + "K).");
        } else if (correct >= 2) {
            addNews(s, "📮 Postal sort: " + correct + "/4 right.");
        } else {
            addNews(s, "📮 Postal sort: lost mail scandal.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTownCrier(GameState s, int correct) {
        if (s.month - s.lastTownCrierMonth < 2) return ActionResult.fail(s, "Town crier cooldown 2 months.");
        s.lastTownCrierMonth = s.month;
        s.player().approval = clamp(s.player().approval + correct / 2, 0, 100);
        if (correct >= 4) {
            s.pressFreedomIndex = clamp(s.pressFreedomIndex + 1, 0, 100);
            addNews(s, "📢 Town crier: every cry clear — citizens informed.");
        } else if (correct >= 2) {
            addNews(s, "📢 Town crier: " + correct + "/4 right.");
        } else {
            addNews(s, "📢 Town crier: confused the proclamations.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRangerPatrol(GameState s, int correct) {
        if (s.month - s.lastRangerPatrolMonth < 3) return ActionResult.fail(s, "Ranger patrol cooldown 3 months.");
        s.lastRangerPatrolMonth = s.month;
        if (correct >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            s.forestCover = clamp(s.forestCover + 1, 0, 100);
            addNews(s, "🌲 Ranger patrol: all sectors secured — wilderness thrives.");
        } else if (correct >= 2) {
            addNews(s, "🌲 Ranger patrol: " + correct + "/4 right.");
        } else {
            addNews(s, "🌲 Ranger patrol: poachers active.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHotSpring(GameState s, int harmony) {
        if (s.month - s.lastHotSpringMonth < 3) return ActionResult.fail(s, "Hot spring cooldown 3 months.");
        long cost = 1_000_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Hot spring spa costs $1M.");
        s.lastHotSpringMonth = s.month;
        s.player().treasury -= cost;
        s.hotSpringSpasOpened++;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 2, 0, 100);
            addNews(s, "♨ Hot spring spa: every bath therapeutic.");
        } else if (harmony >= 4) {
            addNews(s, "♨ Hot spring spa: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "♨ Hot spring spa: minerals clashed — bather complaints.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMapleTap(GameState s, int perfect) {
        if (s.month - s.lastMapleTapMonth < 3) return ActionResult.fail(s, "Maple tap cooldown 3 months.");
        s.lastMapleTapMonth = s.month;
        long revenue = perfect * 300_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🍁 Maple syrup: amber gold flows ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍁 Maple syrup: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍁 Maple syrup: scorched in the boil.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCheeseMaker(GameState s, int score) {
        if (s.month - s.lastCheeseMakerMonth < 2) return ActionResult.fail(s, "Cheese maker cooldown 2 months.");
        s.lastCheeseMakerMonth = s.month;
        s.cheeseWheelsCured++;
        long revenue = score * 250_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧀 Cheese-maker: every wheel sells out ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🧀 Cheese-maker: useful batch (" + score + "/10).");
        } else {
            addNews(s, "🧀 Cheese-maker: cellars smell off.");
        }
        return ActionResult.ok(s);
    }

    // Round 125 — interactive minigames

    public static ActionResult resolveHorseBreeding(GameState s, int perfect) {
        if (s.month - s.lastHorseBreedingMonth < 3) return ActionResult.fail(s, "Horse breeding cooldown 3 months.");
        s.lastHorseBreedingMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🐎 Horse breeding: champion foal — bidders line up.");
        } else if (perfect >= 2) {
            addNews(s, "🐎 Horse breeding: " + perfect + "/4 right calls.");
        } else {
            addNews(s, "🐎 Horse breeding: foal weak in the legs.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEclipseWatch(GameState s, int perfect) {
        if (s.month - s.lastEclipseWatchMonth < 6) return ActionResult.fail(s, "Eclipse cooldown 6 months.");
        s.lastEclipseWatchMonth = s.month;
        if (perfect >= 4) {
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + (s.spaceProgramLevel < 3 ? 1 : 0));
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            addNews(s, "🌒 Eclipse watch: spectacular images — astronomers cheer.");
        } else if (perfect >= 2) {
            addNews(s, "🌒 Eclipse watch: " + perfect + "/4 right observations.");
        } else {
            addNews(s, "🌒 Eclipse watch: bad viewing setup.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStoryteller(GameState s, int perfect) {
        if (s.month - s.lastStorytellerMonth < 2) return ActionResult.fail(s, "Storyteller cooldown 2 months.");
        s.lastStorytellerMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "📖 Storyteller night: rapt audience — books reprint!");
        } else if (perfect >= 2) {
            addNews(s, "📖 Storyteller night: " + perfect + "/4 right tales.");
        } else {
            addNews(s, "📖 Storyteller night: audience nodded off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePigeonLoft(GameState s, int score) {
        if (s.month - s.lastPigeonLoftMonth < 3) return ActionResult.fail(s, "Pigeon loft cooldown 3 months.");
        s.lastPigeonLoftMonth = s.month;
        s.champPigeonsBred++;
        if (score >= 8) {
            s.player().military = clamp(s.player().military + 1, 0, 100);
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🐦 Pigeon loft: messenger flock unrivaled.");
        } else if (score >= 4) {
            addNews(s, "🐦 Pigeon loft: useful (" + score + "/10).");
        } else {
            addNews(s, "🐦 Pigeon loft: birds wouldn't fly straight.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChaiVendor(GameState s, int matches) {
        if (s.month - s.lastChaiVendorMonth < 2) return ActionResult.fail(s, "Chai vendor cooldown 2 months.");
        s.lastChaiVendorMonth = s.month;
        long revenue = matches * 200_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🫖 Chai vendor: secret blend matched — queue down the lane.");
        } else if (matches >= 1) {
            addNews(s, "🫖 Chai vendor: " + matches + "/3 right ($" + (revenue / 1000) + "K).");
        } else {
            addNews(s, "🫖 Chai vendor: brewed wrong masala.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBookbinder(GameState s, int perfect) {
        if (s.month - s.lastBookbinderMonth < 2) return ActionResult.fail(s, "Bookbinder cooldown 2 months.");
        s.lastBookbinderMonth = s.month;
        s.booksBound += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.universityCount = Math.min(5, s.universityCount + (s.universityCount < 5 ? 0 : 0));
            addNews(s, "📚 Bookbinder: every volume museum-quality.");
        } else if (perfect >= 2) {
            addNews(s, "📚 Bookbinder: " + perfect + "/4 stages right.");
        } else {
            addNews(s, "📚 Bookbinder: spine cracked.");
        }
        return ActionResult.ok(s);
    }

    // Round 126 — interactive minigames

    public static ActionResult resolveCarriageRestore(GameState s, int perfect) {
        if (s.month - s.lastCarriageRestoreMonth < 3) return ActionResult.fail(s, "Carriage restoration cooldown 3 months.");
        long cost = 700_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Restoration costs $0.7M.");
        s.lastCarriageRestoreMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.carriagesRestored++;
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🛞 Carriage restored — gleams at the heritage parade.");
        } else if (perfect >= 2) {
            addNews(s, "🛞 Carriage: " + perfect + "/4 right stages.");
        } else {
            addNews(s, "🛞 Carriage: axle never sat right.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMusicBox(GameState s, int perfect) {
        if (s.month - s.lastMusicBoxMonth < 2) return ActionResult.fail(s, "Music box cooldown 2 months.");
        s.lastMusicBoxMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎵 Music box: tinkles like a memory — orders pour in.");
        } else if (perfect >= 2) {
            addNews(s, "🎵 Music box: " + perfect + "/4 cylinders right.");
        } else {
            addNews(s, "🎵 Music box: notes garbled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSnorkelTour(GameState s, int sightings) {
        if (s.month - s.lastSnorkelTourMonth < 2) return ActionResult.fail(s, "Snorkel tour cooldown 2 months.");
        s.lastSnorkelTourMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + sightings, 0, 100);
        if (sightings >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🤿 Snorkel tour: shoals of color — divers thrilled.");
        } else if (sightings >= 2) {
            addNews(s, "🤿 Snorkel tour: " + sightings + "/4 sightings.");
        } else {
            addNews(s, "🤿 Snorkel tour: bleached patches only.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSpiceGarden(GameState s, int harmony) {
        if (s.month - s.lastSpiceGardenMonth < 2) return ActionResult.fail(s, "Spice garden cooldown 2 months.");
        s.lastSpiceGardenMonth = s.month;
        long revenue = harmony * 200_000L;
        s.player().treasury += revenue;
        if (harmony >= 8) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🌶 Spice garden: every plant thrives ($" + (revenue / 1000) + "K).");
        } else if (harmony >= 4) {
            addNews(s, "🌶 Spice garden: useful (" + harmony + "/10).");
        } else {
            addNews(s, "🌶 Spice garden: plants wilted.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSnowmanFest(GameState s, int charm) {
        if (s.month - s.lastSnowmanFestMonth < 2) return ActionResult.fail(s, "Snowman festival cooldown 2 months.");
        s.lastSnowmanFestMonth = s.month;
        s.player().approval = clamp(s.player().approval + charm / 2, 0, 100);
        if (charm >= 8) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "⛄ Snowman festival: TV crews fly in — charming!");
        } else if (charm >= 4) {
            addNews(s, "⛄ Snowman festival: pleasant (" + charm + "/10).");
        } else {
            addNews(s, "⛄ Snowman festival: features fell off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCartographer(GameState s, int perfect) {
        if (s.month - s.lastCartographerMonth < 3) return ActionResult.fail(s, "Cartographer cooldown 3 months.");
        s.lastCartographerMonth = s.month;
        if (perfect >= 4) {
            s.cartographerMaps++;
            s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 1, 0, 100);
            s.universityCount = Math.min(5, s.universityCount + (s.universityCount < 5 ? 0 : 0));
            addNews(s, "🗺 Cartographer: map sells out at every guild hall.");
        } else if (perfect >= 2) {
            addNews(s, "🗺 Cartographer: " + perfect + "/4 sections right.");
        } else {
            addNews(s, "🗺 Cartographer: ink ran in the rain.");
        }
        return ActionResult.ok(s);
    }

    // Round 127 — interactive minigames

    public static ActionResult resolveSpeedSkate(GameState s, int perfect) {
        if (s.month - s.lastSpeedSkateMonth < 2) return ActionResult.fail(s, "Speed skating cooldown 2 months.");
        s.lastSpeedSkateMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "⛸ Speed skating: gold medal time!");
        } else if (perfect >= 2) {
            addNews(s, "⛸ Speed skating: " + perfect + "/4 right laps.");
        } else {
            addNews(s, "⛸ Speed skating: skidded out on the corner.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVinylShop(GameState s, int score) {
        if (s.month - s.lastVinylShopMonth < 2) return ActionResult.fail(s, "Vinyl shop cooldown 2 months.");
        s.lastVinylShopMonth = s.month;
        s.vinylAlbumsSold += 3;
        long revenue = score * 150_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "💿 Vinyl shop: hipsters line the block ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "💿 Vinyl shop: useful day (" + score + "/10).");
        } else {
            addNews(s, "💿 Vinyl shop: bins gather dust.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePumpkinCarve(GameState s, int perfect) {
        if (s.month - s.lastPumpkinCarveMonth < 2) return ActionResult.fail(s, "Pumpkin carving cooldown 2 months.");
        s.lastPumpkinCarveMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            addNews(s, "🎃 Pumpkin carving: lantern goes viral!");
        } else if (perfect >= 2) {
            addNews(s, "🎃 Pumpkin carving: " + perfect + "/4 stages right.");
        } else {
            addNews(s, "🎃 Pumpkin carving: collapsed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWatchSmith(GameState s, int perfect) {
        if (s.month - s.lastWatchSmithMonth < 3) return ActionResult.fail(s, "Watch smithy cooldown 3 months.");
        s.lastWatchSmithMonth = s.month;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "⌚ Watch smithy: chronometer to the second.");
        } else if (perfect >= 2) {
            addNews(s, "⌚ Watch smithy: " + perfect + "/4 right.");
        } else {
            addNews(s, "⌚ Watch smithy: watch lost a minute a day.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveToyWorkshop(GameState s, int score) {
        if (s.month - s.lastToyWorkshopMonth < 2) return ActionResult.fail(s, "Toy workshop cooldown 2 months.");
        s.lastToyWorkshopMonth = s.month;
        s.toysCrafted += 3;
        long revenue = score * 200_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🧸 Toy workshop: every box delights ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🧸 Toy workshop: solid line (" + score + "/10).");
        } else {
            addNews(s, "🧸 Toy workshop: ages mismatched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBobaTea(GameState s, int matches) {
        if (s.month - s.lastBobaTeaMonth < 2) return ActionResult.fail(s, "Boba tea cooldown 2 months.");
        s.lastBobaTeaMonth = s.month;
        long revenue = matches * 150_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🥤 Boba tea: secret special matched — queue down the block!");
        } else if (matches >= 1) {
            addNews(s, "🥤 Boba tea: " + matches + "/3 right ($" + (revenue / 1000) + "K).");
        } else {
            addNews(s, "🥤 Boba tea: gen Z not impressed.");
        }
        return ActionResult.ok(s);
    }

    // Round 128 — interactive minigames

    public static ActionResult resolveAppleCider(GameState s, int perfect) {
        if (s.month - s.lastAppleCiderMonth < 2) return ActionResult.fail(s, "Cider press cooldown 2 months.");
        s.lastAppleCiderMonth = s.month;
        long revenue = perfect * 200_000L;
        s.player().treasury += revenue;
        s.ciderGallonsSold += perfect;
        if (perfect >= 4) {
            addNews(s, "🍎 Cider press: full barrels sold out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍎 Cider press: " + perfect + "/4 batches right.");
        } else {
            addNews(s, "🍎 Cider press: vinegar tang.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBirdCalling(GameState s, int perfect) {
        if (s.month - s.lastBirdCallingMonth < 2) return ActionResult.fail(s, "Bird calling cooldown 2 months.");
        s.lastBirdCallingMonth = s.month;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦜 Bird calling: every species fooled — judges award gold.");
        } else if (perfect >= 2) {
            addNews(s, "🦜 Bird calling: " + perfect + "/4 right calls.");
        } else {
            addNews(s, "🦜 Bird calling: only scared off pigeons.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHandPies(GameState s, int score) {
        if (s.month - s.lastHandPiesMonth < 2) return ActionResult.fail(s, "Hand pies cooldown 2 months.");
        s.lastHandPiesMonth = s.month;
        long revenue = score * 100_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🥟 Hand pies: every pasty steaming hot ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥟 Hand pies: useful (" + score + "/10).");
        } else {
            addNews(s, "🥟 Hand pies: soggy bottoms.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLockKey(GameState s, int perfect) {
        if (s.month - s.lastLockKeyMonth < 2) return ActionResult.fail(s, "Lock & key cooldown 2 months.");
        s.lastLockKeyMonth = s.month;
        if (perfect >= 4) {
            s.crimeRate = Math.max(0, s.crimeRate - 2);
            addNews(s, "🔒 Lock & key: every safe smith-secured.");
        } else if (perfect >= 2) {
            addNews(s, "🔒 Lock & key: " + perfect + "/4 right.");
        } else {
            addNews(s, "🔒 Lock & key: thieves laugh at the bolt.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRibbonDance(GameState s, int perfect) {
        if (s.month - s.lastRibbonDanceMonth < 2) return ActionResult.fail(s, "Ribbon dance cooldown 2 months.");
        s.lastRibbonDanceMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎀 Ribbon dance: silk arcs paint the air.");
        } else if (perfect >= 2) {
            addNews(s, "🎀 Ribbon dance: " + perfect + "/4 right movements.");
        } else {
            addNews(s, "🎀 Ribbon dance: ribbons tangled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSpotlightOp(GameState s, int perfect) {
        if (s.month - s.lastSpotlightOpMonth < 2) return ActionResult.fail(s, "Spotlight op cooldown 2 months.");
        s.lastSpotlightOpMonth = s.month;
        s.spotlightShowsRun++;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🔦 Spotlight op: every cue dead-on — director smiles.");
        } else if (perfect >= 2) {
            addNews(s, "🔦 Spotlight op: " + perfect + "/4 right cues.");
        } else {
            addNews(s, "🔦 Spotlight op: missed the lead actor.");
        }
        return ActionResult.ok(s);
    }

    // Round 129 — interactive minigames

    public static ActionResult resolveMarineBiology(GameState s, int perfect) {
        if (s.month - s.lastMarineBiologyMonth < 3) return ActionResult.fail(s, "Marine biology cooldown 3 months.");
        s.lastMarineBiologyMonth = s.month;
        s.marineSpecimens += perfect;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            s.universityCount = Math.min(5, s.universityCount + (s.universityCount < 5 ? 0 : 0));
            addNews(s, "🔬 Marine biology: new species described — peer review accepts.");
        } else if (perfect >= 2) {
            addNews(s, "🔬 Marine biology: " + perfect + "/4 right.");
        } else {
            addNews(s, "🔬 Marine biology: misclassified the catches.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveQuiltBee(GameState s, int perfect) {
        if (s.month - s.lastQuiltBeeMonth < 2) return ActionResult.fail(s, "Quilt bee cooldown 2 months.");
        s.lastQuiltBeeMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🧵 Quilt bee: heirloom completed — auctioneer awed.");
        } else if (perfect >= 2) {
            addNews(s, "🧵 Quilt bee: " + perfect + "/4 right squares.");
        } else {
            addNews(s, "🧵 Quilt bee: seams gave way.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDogShow(GameState s, int score) {
        if (s.month - s.lastDogShowMonth < 3) return ActionResult.fail(s, "Dog show cooldown 3 months.");
        s.lastDogShowMonth = s.month;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🐕 Dog show: Best in Show — kennel clubs cheer.");
        } else if (score >= 4) {
            addNews(s, "🐕 Dog show: solid showing (" + score + "/10).");
        } else {
            addNews(s, "🐕 Dog show: breeds mismatched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBowMaker(GameState s, int perfect) {
        if (s.month - s.lastBowMakerMonth < 3) return ActionResult.fail(s, "Bow maker cooldown 3 months.");
        s.lastBowMakerMonth = s.month;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            s.player().military = clamp(s.player().military + 1, 0, 100);
            addNews(s, "🏹 Bow maker: longbow as straight as truth.");
        } else if (perfect >= 2) {
            addNews(s, "🏹 Bow maker: " + perfect + "/4 right stages.");
        } else {
            addNews(s, "🏹 Bow maker: stave cracked on draw.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStampDesigner(GameState s, int score) {
        if (s.month - s.lastStampDesignerMonth < 3) return ActionResult.fail(s, "Stamp designer cooldown 3 months.");
        s.lastStampDesignerMonth = s.month;
        s.stampSeriesIssued++;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "📬 Postage stamps: collectors bid up the sheet.");
        } else if (score >= 4) {
            addNews(s, "📬 Postage stamps: serviceable (" + score + "/10).");
        } else {
            addNews(s, "📬 Postage stamps: muddy color separation.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePhotoStudio(GameState s, int perfect) {
        if (s.month - s.lastPhotoStudioMonth < 2) return ActionResult.fail(s, "Photo studio cooldown 2 months.");
        s.lastPhotoStudioMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "📷 Photography studio: every sitting magazine-worthy.");
        } else if (perfect >= 2) {
            addNews(s, "📷 Photography studio: " + perfect + "/4 right.");
        } else {
            addNews(s, "📷 Photography studio: blurry session.");
        }
        return ActionResult.ok(s);
    }

    // Round 130 — interactive minigames

    public static ActionResult resolveLacrosse(GameState s, int goals) {
        if (s.month - s.lastLacrosseMonth < 2) return ActionResult.fail(s, "Lacrosse cooldown 2 months.");
        s.lastLacrosseMonth = s.month;
        if (goals >= 4) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🥍 Lacrosse: hat-trick plus — championship clinched!");
        } else if (goals >= 2) {
            addNews(s, "🥍 Lacrosse: " + goals + " plays connected.");
        } else {
            addNews(s, "🥍 Lacrosse: midfield lost.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAquaponics(GameState s, int perfect) {
        if (s.month - s.lastAquaponicsMonth < 3) return ActionResult.fail(s, "Aquaponics cooldown 3 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Aquaponics costs $0.8M.");
        s.lastAquaponicsMonth = s.month;
        s.player().treasury -= cost;
        s.aquaponicsHarvests++;
        s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
        s.fisheryHealth = clamp(s.fisheryHealth + 1, 0, 100);
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🐟 Aquaponics: lush yield — closed loop closed.");
        } else if (perfect >= 2) {
            addNews(s, "🐟 Aquaponics: " + perfect + "/4 cycles right.");
        } else {
            addNews(s, "🐟 Aquaponics: pH crash killed the trout.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSubTour(GameState s, int sightings) {
        if (s.month - s.lastSubTourMonth < 3) return ActionResult.fail(s, "Submarine tour cooldown 3 months.");
        s.lastSubTourMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + sightings, 0, 100);
        if (sightings >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚢 Submarine tour: passengers awed by the deep.");
        } else if (sightings >= 2) {
            addNews(s, "🚢 Submarine tour: " + sightings + "/4 sightings.");
        } else {
            addNews(s, "🚢 Submarine tour: porthole fogged.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSolarCooker(GameState s, int score) {
        if (s.month - s.lastSolarCookerMonth < 2) return ActionResult.fail(s, "Solar cooker cooldown 2 months.");
        s.lastSolarCookerMonth = s.month;
        s.player().approval = clamp(s.player().approval + score / 2, 0, 100);
        if (score >= 8) {
            s.renewableShare = clamp(s.renewableShare + 1, 0, 100);
            addNews(s, "☀ Solar cooker: feast cooked with sunshine.");
        } else if (score >= 4) {
            addNews(s, "☀ Solar cooker: useful (" + score + "/10).");
        } else {
            addNews(s, "☀ Solar cooker: cloud passed at the wrong moment.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBlossomFest(GameState s, int harmony) {
        if (s.month - s.lastBlossomFestMonth < 3) return ActionResult.fail(s, "Blossom festival cooldown 3 months.");
        long cost = 700_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Festival costs $0.7M.");
        s.lastBlossomFestMonth = s.month;
        s.player().treasury -= cost;
        s.blossomFestivals++;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            addNews(s, "🌸 Cherry blossom festival: pink petals drift across the city.");
        } else if (harmony >= 4) {
            addNews(s, "🌸 Cherry blossom festival: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "🌸 Cherry blossom festival: clashing displays.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBanjoPlayer(GameState s, int perfect) {
        if (s.month - s.lastBanjoPlayerMonth < 2) return ActionResult.fail(s, "Banjo player cooldown 2 months.");
        s.lastBanjoPlayerMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🪕 Banjo: porch beats turn heads.");
        } else if (perfect >= 2) {
            addNews(s, "🪕 Banjo: " + perfect + "/4 right reels.");
        } else {
            addNews(s, "🪕 Banjo: strings out of tune.");
        }
        return ActionResult.ok(s);
    }

    // Round 131 — interactive minigames

    public static ActionResult resolveTrapeze(GameState s, int perfect) {
        if (s.month - s.lastTrapezeMonth < 3) return ActionResult.fail(s, "Trapeze cooldown 3 months.");
        s.lastTrapezeMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🎪 Trapeze: flawless flying — circus tents sell out.");
        } else if (perfect >= 2) {
            addNews(s, "🎪 Trapeze: " + perfect + "/4 right releases.");
        } else {
            s.player().approval = Math.max(0, s.player().approval - 2);
            addNews(s, "🎪 Trapeze: missed grip — net caught the fall.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHedgeMaze(GameState s, int perfect) {
        if (s.month - s.lastHedgeMazeMonth < 4) return ActionResult.fail(s, "Hedge maze cooldown 4 months.");
        long cost = 1_200_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Maze costs $1.2M.");
        s.lastHedgeMazeMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.hedgeMazesDesigned++;
            s.tourismLevel = clamp(s.tourismLevel + 3, 0, 100);
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🌿 Hedge maze: enchanting paths — tourists wander for hours.");
        } else if (perfect >= 2) {
            addNews(s, "🌿 Hedge maze: " + perfect + "/4 right corners.");
        } else {
            addNews(s, "🌿 Hedge maze: dead ends frustrate visitors.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBeachCleanup(GameState s, int perfect) {
        if (s.month - s.lastBeachCleanupMonth < 2) return ActionResult.fail(s, "Beach cleanup cooldown 2 months.");
        s.lastBeachCleanupMonth = s.month;
        s.biodiversityIndex = clamp(s.biodiversityIndex + perfect / 2, 0, 100);
        s.fisheryHealth = clamp(s.fisheryHealth + perfect / 2, 0, 100);
        if (perfect >= 4) {
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🌊 Beach cleanup: pristine sands restored.");
        } else if (perfect >= 2) {
            addNews(s, "🌊 Beach cleanup: " + perfect + "/4 zones right.");
        } else {
            addNews(s, "🌊 Beach cleanup: trash still abounds.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCostumeShop(GameState s, int score) {
        if (s.month - s.lastCostumeShopMonth < 2) return ActionResult.fail(s, "Costume shop cooldown 2 months.");
        s.lastCostumeShopMonth = s.month;
        long revenue = score * 150_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "👗 Costume shop: every rack rented ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "👗 Costume shop: useful (" + score + "/10).");
        } else {
            addNews(s, "👗 Costume shop: eras clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDonutShop(GameState s, int score) {
        if (s.month - s.lastDonutShopMonth < 2) return ActionResult.fail(s, "Donut shop cooldown 2 months.");
        s.lastDonutShopMonth = s.month;
        s.donutBoxesSold += 3;
        long revenue = score * 120_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍩 Donut shop: lines out the door ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🍩 Donut shop: useful (" + score + "/10).");
        } else {
            addNews(s, "🍩 Donut shop: weird filling combos.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLifeguard(GameState s, int perfect) {
        if (s.month - s.lastLifeguardMonth < 2) return ActionResult.fail(s, "Lifeguard cooldown 2 months.");
        s.lastLifeguardMonth = s.month;
        if (perfect >= 4) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛟 Lifeguard drill: every call answered right.");
        } else if (perfect >= 2) {
            addNews(s, "🛟 Lifeguard drill: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛟 Lifeguard drill: failed evaluation.");
        }
        return ActionResult.ok(s);
    }

    // Round 132 — interactive minigames

    public static ActionResult resolveSnowGlobe(GameState s, int score) {
        if (s.month - s.lastSnowGlobeMonth < 2) return ActionResult.fail(s, "Snow globe cooldown 2 months.");
        s.lastSnowGlobeMonth = s.month;
        s.snowGlobesPainted += 3;
        long revenue = score * 100_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🌐 Snow globes: collector items ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🌐 Snow globes: useful (" + score + "/10).");
        } else {
            addNews(s, "🌐 Snow globes: themes mismatched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStableHand(GameState s, int perfect) {
        if (s.month - s.lastStableHandMonth < 2) return ActionResult.fail(s, "Stable hand cooldown 2 months.");
        s.lastStableHandMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🐎 Stable hand: every horse spotless.");
        } else if (perfect >= 2) {
            addNews(s, "🐎 Stable hand: " + perfect + "/4 right chores.");
        } else {
            addNews(s, "🐎 Stable hand: stalls reek.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePhoMaster(GameState s, int matches) {
        if (s.month - s.lastPhoMasterMonth < 2) return ActionResult.fail(s, "Pho master cooldown 2 months.");
        s.lastPhoMasterMonth = s.month;
        long revenue = matches * 200_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🍜 Pho master: secret broth matched — diners weep with joy!");
        } else if (matches >= 1) {
            addNews(s, "🍜 Pho master: " + matches + "/3 right.");
        } else {
            addNews(s, "🍜 Pho master: weak broth.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSeaStar(GameState s, int perfect) {
        if (s.month - s.lastSeaStarMonth < 3) return ActionResult.fail(s, "Sea star cooldown 3 months.");
        s.lastSeaStarMonth = s.month;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            s.fisheryHealth = clamp(s.fisheryHealth + 1, 0, 100);
            addNews(s, "⭐ Sea star conservancy: populations rebound.");
        } else if (perfect >= 2) {
            addNews(s, "⭐ Sea star: " + perfect + "/4 right calls.");
        } else {
            addNews(s, "⭐ Sea star: wasting disease spread.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSourdough(GameState s, int perfect) {
        if (s.month - s.lastSourdoughMonth < 2) return ActionResult.fail(s, "Sourdough cooldown 2 months.");
        s.lastSourdoughMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🍞 Sourdough: ear-cracking crust — bakers' guild applauds.");
        } else if (perfect >= 2) {
            addNews(s, "🍞 Sourdough: " + perfect + "/4 right stages.");
        } else {
            addNews(s, "🍞 Sourdough: dense brick.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePizzaMaker(GameState s, int score) {
        if (s.month - s.lastPizzaMakerMonth < 2) return ActionResult.fail(s, "Pizza maker cooldown 2 months.");
        s.lastPizzaMakerMonth = s.month;
        s.pizzasServed += 3;
        long revenue = score * 120_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🍕 Pizza maker: queues stretch around the block ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🍕 Pizza maker: useful (" + score + "/10).");
        } else {
            addNews(s, "🍕 Pizza maker: weird toppings.");
        }
        return ActionResult.ok(s);
    }

    // Round 133 — interactive minigames

    public static ActionResult resolveHurdyGurdy(GameState s, int perfect) {
        if (s.month - s.lastHurdyGurdyMonth < 2) return ActionResult.fail(s, "Hurdy-gurdy cooldown 2 months.");
        s.lastHurdyGurdyMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪈 Hurdy-gurdy: medieval revival at the square.");
        } else if (perfect >= 2) {
            addNews(s, "🪈 Hurdy-gurdy: " + perfect + "/4 right reels.");
        } else {
            addNews(s, "🪈 Hurdy-gurdy: wheezing drones.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveConcierge(GameState s, int correct) {
        if (s.month - s.lastConciergeMonth < 2) return ActionResult.fail(s, "Concierge cooldown 2 months.");
        s.lastConciergeMonth = s.month;
        s.conciergeRequestsHandled += correct;
        long revenue = correct * 100_000L;
        s.player().treasury += revenue;
        if (correct >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            s.reputationIndex = clamp(s.reputationIndex + 1, 0, 100);
            addNews(s, "🤵 Concierge: every request handled ($" + (revenue / 1000) + "K tip).");
        } else if (correct >= 2) {
            addNews(s, "🤵 Concierge: " + correct + "/4 right.");
        } else {
            addNews(s, "🤵 Concierge: complaints to manager.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWildlifeCensus(GameState s, int perfect) {
        if (s.month - s.lastWildlifeCensusMonth < 3) return ActionResult.fail(s, "Wildlife census cooldown 3 months.");
        s.lastWildlifeCensusMonth = s.month;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            s.universityCount = Math.min(5, s.universityCount + (s.universityCount < 5 ? 0 : 0));
            addNews(s, "🦭 Wildlife census: data quality top-tier.");
        } else if (perfect >= 2) {
            addNews(s, "🦭 Wildlife census: " + perfect + "/4 right.");
        } else {
            addNews(s, "🦭 Wildlife census: data unusable.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWallpaper(GameState s, int score) {
        if (s.month - s.lastWallpaperMonth < 2) return ActionResult.fail(s, "Wallpaper cooldown 2 months.");
        s.lastWallpaperMonth = s.month;
        s.wallpaperRolls += 3;
        long revenue = score * 100_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🛋 Wallpaper: rolls fly off the shelves ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🛋 Wallpaper: useful (" + score + "/10).");
        } else {
            addNews(s, "🛋 Wallpaper: returns pile up.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEtiquette(GameState s, int perfect) {
        if (s.month - s.lastEtiquetteMonth < 2) return ActionResult.fail(s, "Etiquette tutor cooldown 2 months.");
        s.lastEtiquetteMonth = s.month;
        if (perfect >= 4) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🪞 Etiquette tutor: every gesture grace itself.");
        } else if (perfect >= 2) {
            addNews(s, "🪞 Etiquette tutor: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪞 Etiquette tutor: glaring breach of protocol.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBagelSlice(GameState s, int perfect) {
        if (s.month - s.lastBagelSliceMonth < 2) return ActionResult.fail(s, "Bagel slicer cooldown 2 months.");
        s.lastBagelSliceMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🥯 Bagel slicer: every batch right ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥯 Bagel slicer: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥯 Bagel slicer: lopsided slices.");
        }
        return ActionResult.ok(s);
    }

    // Round 134 — interactive minigames

    public static ActionResult resolveWaxCylinder(GameState s, int perfect) {
        if (s.month - s.lastWaxCylinderMonth < 2) return ActionResult.fail(s, "Wax cylinder cooldown 2 months.");
        s.lastWaxCylinderMonth = s.month;
        s.waxRecordings += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "📻 Wax cylinder studio: clean recordings — historic music archive grows.");
        } else if (perfect >= 2) {
            addNews(s, "📻 Wax cylinder: " + perfect + "/4 right.");
        } else {
            addNews(s, "📻 Wax cylinder: cylinders shattered.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCrystalCave(GameState s, int perfect) {
        if (s.month - s.lastCrystalCaveMonth < 3) return ActionResult.fail(s, "Crystal cave cooldown 3 months.");
        s.lastCrystalCaveMonth = s.month;
        s.tourismLevel = clamp(s.tourismLevel + perfect, 0, 100);
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "💎 Crystal cave tour: every visitor awed.");
        } else if (perfect >= 2) {
            addNews(s, "💎 Crystal cave: " + perfect + "/4 right ID.");
        } else {
            addNews(s, "💎 Crystal cave: guide mistook the rocks.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEmpanada(GameState s, int score) {
        if (s.month - s.lastEmpanadaMonth < 2) return ActionResult.fail(s, "Empanada cooldown 2 months.");
        s.lastEmpanadaMonth = s.month;
        long revenue = score * 130_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥟 Empanada stand: pastries fly off the tray ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥟 Empanada stand: useful (" + score + "/10).");
        } else {
            addNews(s, "🥟 Empanada stand: fillings clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTelescopeWorkshop(GameState s, int perfect) {
        if (s.month - s.lastTelescopeWorkshopMonth < 3) return ActionResult.fail(s, "Telescope workshop cooldown 3 months.");
        s.lastTelescopeWorkshopMonth = s.month;
        if (perfect >= 4) {
            s.telescopesAssembled++;
            s.spaceProgramLevel = Math.min(3, s.spaceProgramLevel + (s.spaceProgramLevel < 3 ? 1 : 0));
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🔭 Telescope workshop: optics rival the masters.");
        } else if (perfect >= 2) {
            addNews(s, "🔭 Telescope workshop: " + perfect + "/4 right stages.");
        } else {
            addNews(s, "🔭 Telescope workshop: lens scratched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCabDriver(GameState s, int correct) {
        if (s.month - s.lastCabDriverMonth < 2) return ActionResult.fail(s, "Cab driver cooldown 2 months.");
        s.lastCabDriverMonth = s.month;
        long revenue = correct * 100_000L;
        s.player().treasury += revenue;
        if (correct >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚖 Cab driver: tips piling up ($" + (revenue / 1000) + "K).");
        } else if (correct >= 2) {
            addNews(s, "🚖 Cab driver: " + correct + "/4 right.");
        } else {
            addNews(s, "🚖 Cab driver: bad ratings.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTugboat(GameState s, int perfect) {
        if (s.month - s.lastTugboatMonth < 2) return ActionResult.fail(s, "Tugboat cooldown 2 months.");
        s.lastTugboatMonth = s.month;
        if (perfect >= 4) {
            s.portLevel = Math.min(3, s.portLevel + (s.portLevel < 3 ? 1 : 0));
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "⚓ Tugboat captain: every berth flawless.");
        } else if (perfect >= 2) {
            addNews(s, "⚓ Tugboat: " + perfect + "/4 right calls.");
        } else {
            addNews(s, "⚓ Tugboat: a freighter grazed the pier.");
        }
        return ActionResult.ok(s);
    }

    // Round 135 — interactive minigames

    public static ActionResult resolveCroissant(GameState s, int score) {
        if (s.month - s.lastCroissantMonth < 2) return ActionResult.fail(s, "Croissant cooldown 2 months.");
        s.lastCroissantMonth = s.month;
        s.croissantsSold += 3;
        long revenue = score * 130_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥐 Croissant bakery: queues at 6am ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥐 Croissant bakery: useful (" + score + "/10).");
        } else {
            addNews(s, "🥐 Croissant bakery: lamination failed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTarot(GameState s, int perfect) {
        if (s.month - s.lastTarotMonth < 2) return ActionResult.fail(s, "Tarot cooldown 2 months.");
        s.lastTarotMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            addNews(s, "🎴 Tarot reading: clients leave amazed.");
        } else if (perfect >= 2) {
            addNews(s, "🎴 Tarot reading: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎴 Tarot reading: cards reversed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMarionette(GameState s, int perfect) {
        if (s.month - s.lastMarionetteMonth < 2) return ActionResult.fail(s, "Marionette cooldown 2 months.");
        s.lastMarionetteMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎭 Marionette theater: every string snapped to attention.");
        } else if (perfect >= 2) {
            addNews(s, "🎭 Marionette theater: " + perfect + "/4 right scenes.");
        } else {
            addNews(s, "🎭 Marionette theater: tangled the puppets.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRotiChef(GameState s, int matches) {
        if (s.month - s.lastRotiChefMonth < 2) return ActionResult.fail(s, "Roti chef cooldown 2 months.");
        s.lastRotiChefMonth = s.month;
        long revenue = matches * 180_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🫓 Roti chef: secret thali matched — line up!");
        } else if (matches >= 1) {
            addNews(s, "🫓 Roti chef: " + matches + "/3 right.");
        } else {
            addNews(s, "🫓 Roti chef: spice profile wrong.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWindowWasher(GameState s, int perfect) {
        if (s.month - s.lastWindowWasherMonth < 2) return ActionResult.fail(s, "Window washer cooldown 2 months.");
        s.lastWindowWasherMonth = s.month;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🏗 Window washer: every pane gleams ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🏗 Window washer: " + perfect + "/4 right.");
        } else {
            addNews(s, "🏗 Window washer: streaky panes.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFountainBuilder(GameState s, int perfect) {
        if (s.month - s.lastFountainBuilderMonth < 4) return ActionResult.fail(s, "Fountain cooldown 4 months.");
        long cost = 1_400_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Fountain costs $1.4M.");
        s.lastFountainBuilderMonth = s.month;
        s.player().treasury -= cost;
        if (perfect >= 4) {
            s.fountainsBuilt++;
            s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 1, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "⛲ Fountain: jets dance in the plaza — postcard moment.");
        } else if (perfect >= 2) {
            addNews(s, "⛲ Fountain: " + perfect + "/4 right stages.");
        } else {
            addNews(s, "⛲ Fountain: leaks before opening day.");
        }
        return ActionResult.ok(s);
    }

    // Round 136 — interactive minigames

    public static ActionResult resolveConductorTest(GameState s, int perfect) {
        if (s.month - s.lastConductorTestMonth < 2) return ActionResult.fail(s, "Conductor test cooldown 2 months.");
        s.lastConductorTestMonth = s.month;
        if (perfect >= 4) {
            s.railNetworkLevel = Math.min(3, s.railNetworkLevel + (s.railNetworkLevel < 3 ? 1 : 0));
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚉 Conductor test: certified ahead of schedule.");
        } else if (perfect >= 2) {
            addNews(s, "🚉 Conductor test: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚉 Conductor test: failed — back to depot.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTatami(GameState s, int perfect) {
        if (s.month - s.lastTatamiMonth < 2) return ActionResult.fail(s, "Tatami cooldown 2 months.");
        s.lastTatamiMonth = s.month;
        s.tatamiMatsLaid += perfect;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🛕 Tatami maker: every mat fits without a gap.");
        } else if (perfect >= 2) {
            addNews(s, "🛕 Tatami maker: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛕 Tatami maker: edges frayed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTagine(GameState s, int matches) {
        if (s.month - s.lastTagineMonth < 2) return ActionResult.fail(s, "Tagine cooldown 2 months.");
        s.lastTagineMonth = s.month;
        long revenue = matches * 200_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🍲 Tagine master: secret recipe matched!");
        } else if (matches >= 1) {
            addNews(s, "🍲 Tagine master: " + matches + "/3 right.");
        } else {
            addNews(s, "🍲 Tagine master: heat profile wrong.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBeachcomber(GameState s, int perfect) {
        if (s.month - s.lastBeachcomberMonth < 2) return ActionResult.fail(s, "Beachcomber cooldown 2 months.");
        s.lastBeachcomberMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🐚 Beachcomber: rare finds sold at the gallery ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🐚 Beachcomber: " + perfect + "/4 right finds.");
        } else {
            addNews(s, "🐚 Beachcomber: bag came home empty.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRamenBar(GameState s, int score) {
        if (s.month - s.lastRamenBarMonth < 2) return ActionResult.fail(s, "Ramen bar cooldown 2 months.");
        s.lastRamenBarMonth = s.month;
        s.ramenBowlsServed += 3;
        long revenue = score * 150_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍜 Ramen bar: every bowl slurped ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🍜 Ramen bar: useful (" + score + "/10).");
        } else {
            addNews(s, "🍜 Ramen bar: toppings mismatched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGelatoStand(GameState s, int score) {
        if (s.month - s.lastGelatoStandMonth < 2) return ActionResult.fail(s, "Gelato cooldown 2 months.");
        s.lastGelatoStandMonth = s.month;
        long revenue = score * 100_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍦 Gelato stand: every cone perfetto ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🍦 Gelato stand: useful (" + score + "/10).");
        } else {
            addNews(s, "🍦 Gelato stand: flavors clashed.");
        }
        return ActionResult.ok(s);
    }

    // Round 137 — interactive minigames

    public static ActionResult resolveLemonade(GameState s, int perfect) {
        if (s.month - s.lastLemonadeMonth < 2) return ActionResult.fail(s, "Lemonade cooldown 2 months.");
        s.lastLemonadeMonth = s.month;
        s.lemonadeStallsRun += perfect;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🍋 Lemonade: every stall sold out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍋 Lemonade: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍋 Lemonade: too tart for patrons.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHammerThrow(GameState s, int perfect) {
        if (s.month - s.lastHammerThrowMonth < 2) return ActionResult.fail(s, "Hammer throw cooldown 2 months.");
        s.lastHammerThrowMonth = s.month;
        if (perfect >= 4) {
            s.nationalPride = clamp(s.nationalPride + 2, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🔨 Hammer throw: record distance!");
        } else if (perfect >= 2) {
            addNews(s, "🔨 Hammer throw: " + perfect + "/4 right.");
        } else {
            addNews(s, "🔨 Hammer throw: foul throws.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMacaron(GameState s, int score) {
        if (s.month - s.lastMacaronMonth < 2) return ActionResult.fail(s, "Macaron cooldown 2 months.");
        s.lastMacaronMonth = s.month;
        long revenue = score * 100_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🟢 Macaron bakery: every box dazzling ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🟢 Macaron bakery: useful (" + score + "/10).");
        } else {
            addNews(s, "🟢 Macaron bakery: cracked shells.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGemCutter(GameState s, int perfect) {
        if (s.month - s.lastGemCutterMonth < 3) return ActionResult.fail(s, "Gem cutter cooldown 3 months.");
        s.lastGemCutterMonth = s.month;
        s.gemsCut += perfect;
        long revenue = perfect * 300_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "💎 Gem cutter: every stone catches light ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "💎 Gem cutter: " + perfect + "/4 right.");
        } else {
            addNews(s, "💎 Gem cutter: shattered a sapphire.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveEggSpoon(GameState s, int perfect) {
        if (s.month - s.lastEggSpoonMonth < 2) return ActionResult.fail(s, "Egg-and-spoon cooldown 2 months.");
        s.lastEggSpoonMonth = s.month;
        s.player().approval = clamp(s.player().approval + perfect / 2, 0, 100);
        if (perfect >= 4) {
            addNews(s, "🥄 Egg-and-spoon: blue ribbon!");
        } else if (perfect >= 2) {
            addNews(s, "🥄 Egg-and-spoon: " + perfect + "/4 clean legs.");
        } else {
            addNews(s, "🥄 Egg-and-spoon: yolk on the lawn.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePloughMatch(GameState s, int perfect) {
        if (s.month - s.lastPloughMatchMonth < 3) return ActionResult.fail(s, "Plough match cooldown 3 months.");
        s.lastPloughMatchMonth = s.month;
        if (perfect >= 4) {
            s.forestCover = clamp(s.forestCover + 0, 0, 100);
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🌾 Horse plough match: arrow-straight furrows — champion!");
        } else if (perfect >= 2) {
            addNews(s, "🌾 Plough match: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌾 Plough match: zig-zag mess.");
        }
        return ActionResult.ok(s);
    }

    // Round 138 — interactive minigames

    public static ActionResult resolveCobbler(GameState s, int perfect) {
        if (s.month - s.lastCobblerMonth < 2) return ActionResult.fail(s, "Cobbler cooldown 2 months.");
        s.lastCobblerMonth = s.month;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "👞 Cobbler: every pair fits like a glove ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "👞 Cobbler: " + perfect + "/4 right.");
        } else {
            addNews(s, "👞 Cobbler: returns piled high.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFalafel(GameState s, int score) {
        if (s.month - s.lastFalafelMonth < 2) return ActionResult.fail(s, "Falafel cooldown 2 months.");
        s.lastFalafelMonth = s.month;
        long revenue = score * 110_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥙 Falafel stand: wraps fly off the grill ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥙 Falafel stand: useful (" + score + "/10).");
        } else {
            addNews(s, "🥙 Falafel stand: toppings clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTomatoHouse(GameState s, int perfect) {
        if (s.month - s.lastTomatoHouseMonth < 2) return ActionResult.fail(s, "Tomato greenhouse cooldown 2 months.");
        s.lastTomatoHouseMonth = s.month;
        long revenue = perfect * 120_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🍅 Tomato greenhouse: bumper harvest ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍅 Tomato greenhouse: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍅 Tomato greenhouse: blossom-end rot.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHandLoom(GameState s, int perfect) {
        if (s.month - s.lastHandLoomMonth < 3) return ActionResult.fail(s, "Hand loom cooldown 3 months.");
        s.lastHandLoomMonth = s.month;
        s.rugsWoven += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🪡 Hand-loomed rug: showroom piece.");
        } else if (perfect >= 2) {
            addNews(s, "🪡 Hand loom: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪡 Hand loom: warp threads broke.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVinylMaster(GameState s, int perfect) {
        if (s.month - s.lastVinylMasterMonth < 2) return ActionResult.fail(s, "Vinyl mastering cooldown 2 months.");
        s.lastVinylMasterMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎧 Vinyl mastering: gold-standard pressing.");
        } else if (perfect >= 2) {
            addNews(s, "🎧 Vinyl mastering: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎧 Vinyl mastering: master clipped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveParkDesign(GameState s, int score) {
        if (s.month - s.lastParkDesignMonth < 3) return ActionResult.fail(s, "Park design cooldown 3 months.");
        long cost = 900_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Park costs $0.9M.");
        s.lastParkDesignMonth = s.month;
        s.player().treasury -= cost;
        s.parksDesigned++;
        s.urbanPlanningIndex = clamp(s.urbanPlanningIndex + 1, 0, 100);
        s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 3, 0, 100);
            addNews(s, "🛝 Children's park: families queue at the gate.");
        } else if (score >= 4) {
            addNews(s, "🛝 Children's park: pleasant (" + score + "/10).");
        } else {
            addNews(s, "🛝 Children's park: features clashed.");
        }
        return ActionResult.ok(s);
    }

    // Round 139 — interactive minigames

    public static ActionResult resolvePieFestival(GameState s, int score) {
        if (s.month - s.lastPieFestivalMonth < 3) return ActionResult.fail(s, "Pie festival cooldown 3 months.");
        s.lastPieFestivalMonth = s.month;
        s.piesBaked += 3;
        long revenue = score * 130_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🥧 Pie festival: every pie cleaned out ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥧 Pie festival: useful (" + score + "/10).");
        } else {
            addNews(s, "🥧 Pie festival: pastry clashed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBicycleRestore(GameState s, int perfect) {
        if (s.month - s.lastBicycleRestoreMonth < 2) return ActionResult.fail(s, "Bicycle restore cooldown 2 months.");
        s.lastBicycleRestoreMonth = s.month;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🚲 Bicycle restoration: every bike rolls like new ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚲 Bicycle restoration: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚲 Bicycle restoration: spokes still bent.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMangoFestival(GameState s, int score) {
        if (s.month - s.lastMangoFestivalMonth < 3) return ActionResult.fail(s, "Mango festival cooldown 3 months.");
        s.lastMangoFestivalMonth = s.month;
        long revenue = score * 150_000L;
        s.player().treasury += revenue;
        s.tourismLevel = clamp(s.tourismLevel + score / 2, 0, 100);
        if (score >= 8) {
            s.nationalPride = clamp(s.nationalPride + 1, 0, 100);
            addNews(s, "🥭 Mango festival: sweet juice everywhere — joyful crowds!");
        } else if (score >= 4) {
            addNews(s, "🥭 Mango festival: pleasant (" + score + "/10).");
        } else {
            addNews(s, "🥭 Mango festival: varieties picked too early.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMarigold(GameState s, int perfect) {
        if (s.month - s.lastMarigoldMonth < 2) return ActionResult.fail(s, "Marigold cooldown 2 months.");
        s.lastMarigoldMonth = s.month;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "💐 Marigold garlands: festivals brighter than ever.");
        } else if (perfect >= 2) {
            addNews(s, "💐 Marigold garlands: " + perfect + "/4 right.");
        } else {
            addNews(s, "💐 Marigold garlands: knots came loose.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTeaHouse(GameState s, int perfect) {
        if (s.month - s.lastTeaHouseMonth < 3) return ActionResult.fail(s, "Tea house cooldown 3 months.");
        long cost = 800_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Tea house costs $0.8M.");
        s.lastTeaHouseMonth = s.month;
        s.player().treasury -= cost;
        s.teaHousesOpened++;
        if (perfect >= 4) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            s.tourismLevel = clamp(s.tourismLevel + 2, 0, 100);
            addNews(s, "🍵 Tea house: every cup ceremony perfect.");
        } else if (perfect >= 2) {
            addNews(s, "🍵 Tea house: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍵 Tea house: bitter brew.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMovieNight(GameState s, int score) {
        if (s.month - s.lastMovieNightMonth < 2) return ActionResult.fail(s, "Movie night cooldown 2 months.");
        s.lastMovieNightMonth = s.month;
        s.player().approval = clamp(s.player().approval + score / 2, 0, 100);
        if (score >= 8) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎬 Outdoor movie night: park packed — viral clips!");
        } else if (score >= 4) {
            addNews(s, "🎬 Outdoor movie night: pleasant (" + score + "/10).");
        } else {
            addNews(s, "🎬 Outdoor movie night: half the crowd left.");
        }
        return ActionResult.ok(s);
    }

    // Round 140 — interactive minigames

    public static ActionResult resolveSandalwood(GameState s, int perfect) {
        if (s.month - s.lastSandalwoodMonth < 3) return ActionResult.fail(s, "Sandalwood cooldown 3 months.");
        s.lastSandalwoodMonth = s.month;
        s.sandalwoodFigures += perfect;
        long revenue = perfect * 250_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪵 Sandalwood carving: fragrant masterworks ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪵 Sandalwood carving: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪵 Sandalwood carving: grain split.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoconutStand(GameState s, int score) {
        if (s.month - s.lastCoconutStandMonth < 2) return ActionResult.fail(s, "Coconut stand cooldown 2 months.");
        s.lastCoconutStandMonth = s.month;
        long revenue = score * 110_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥥 Coconut stand: every machete swing means a sale ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🥥 Coconut stand: useful (" + score + "/10).");
        } else {
            addNews(s, "🥥 Coconut stand: products mismatched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBanyan(GameState s, int perfect) {
        if (s.month - s.lastBanyanMonth < 3) return ActionResult.fail(s, "Banyan cooldown 3 months.");
        s.lastBanyanMonth = s.month;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 2, 0, 100);
            s.forestCover = clamp(s.forestCover + 1, 0, 100);
            addNews(s, "🌳 Banyan tree restored — the great canopy lives.");
        } else if (perfect >= 2) {
            addNews(s, "🌳 Banyan: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌳 Banyan: limb fell on the path.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSaffron(GameState s, int matches) {
        if (s.month - s.lastSaffronMonth < 2) return ActionResult.fail(s, "Saffron sourcing cooldown 2 months.");
        s.lastSaffronMonth = s.month;
        long revenue = matches * 300_000L;
        s.player().treasury += revenue;
        if (matches == 3) {
            s.reputationIndex = clamp(s.reputationIndex + 2, 0, 100);
            addNews(s, "🌶 Saffron: prestige blend matched!");
        } else if (matches >= 1) {
            addNews(s, "🌶 Saffron: " + matches + "/3 right.");
        } else {
            addNews(s, "🌶 Saffron: brokers walk away.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOliveOil(GameState s, int perfect) {
        if (s.month - s.lastOliveOilMonth < 2) return ActionResult.fail(s, "Olive oil cooldown 2 months.");
        s.lastOliveOilMonth = s.month;
        long revenue = perfect * 180_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🫒 Olive oil press: extra virgin quality ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🫒 Olive oil press: " + perfect + "/4 right.");
        } else {
            addNews(s, "🫒 Olive oil press: oxidized batch.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTopiary(GameState s, int harmony) {
        if (s.month - s.lastTopiaryMonth < 3) return ActionResult.fail(s, "Topiary cooldown 3 months.");
        long cost = 700_000L;
        if (s.player().treasury < cost) return ActionResult.fail(s, "Topiary garden costs $0.7M.");
        s.lastTopiaryMonth = s.month;
        s.player().treasury -= cost;
        s.topiariesShaped += 3;
        s.tourismLevel = clamp(s.tourismLevel + harmony / 2, 0, 100);
        if (harmony >= 8) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🌿 Topiary garden: shapes delight every visitor.");
        } else if (harmony >= 4) {
            addNews(s, "🌿 Topiary garden: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "🌿 Topiary garden: lopsided shrubs.");
        }
        return ActionResult.ok(s);
    }

    // Round 141 — interactive minigames

    public static ActionResult resolveSariWeaver(GameState s, int perfect) {
        if (s.month - s.lastSariWeaverMonth < 3) return ActionResult.fail(s, "Sari weaver cooldown 3 months.");
        s.lastSariWeaverMonth = s.month;
        s.sarisWoven += perfect;
        long revenue = perfect * 220_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🥻 Sari weaver: heirloom-grade silk ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥻 Sari weaver: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥻 Sari weaver: warp slipped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVegCarving(GameState s, int perfect) {
        if (s.month - s.lastVegCarvingMonth < 2) return ActionResult.fail(s, "Veg carving cooldown 2 months.");
        s.lastVegCarvingMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥒 Vegetable carving: edible artistry — banquet hit!");
        } else if (perfect >= 2) {
            addNews(s, "🥒 Vegetable carving: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥒 Vegetable carving: nicked a finger.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSugarCane(GameState s, int perfect) {
        if (s.month - s.lastSugarCaneMonth < 2) return ActionResult.fail(s, "Sugar cane cooldown 2 months.");
        s.lastSugarCaneMonth = s.month;
        long revenue = perfect * 120_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🍯 Sugar cane press: jaggery blocks gleam amber ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍯 Sugar cane press: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍯 Sugar cane press: scorched syrup.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBlockPrint(GameState s, int perfect) {
        if (s.month - s.lastBlockPrintMonth < 2) return ActionResult.fail(s, "Block print cooldown 2 months.");
        s.lastBlockPrintMonth = s.month;
        long revenue = perfect * 140_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🟫 Block print: every length crisp ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🟫 Block print: " + perfect + "/4 right.");
        } else {
            addNews(s, "🟫 Block print: dyes ran.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRangoli(GameState s, int harmony) {
        if (s.month - s.lastRangoliMonth < 2) return ActionResult.fail(s, "Rangoli cooldown 2 months.");
        s.lastRangoliMonth = s.month;
        if (harmony >= 8) {
            s.religiousHarmony = clamp(s.religiousHarmony + 2, 0, 100);
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🌸 Rangoli: doorstep designs welcome everyone.");
        } else if (harmony >= 4) {
            addNews(s, "🌸 Rangoli: pleasant (" + harmony + "/10).");
        } else {
            addNews(s, "🌸 Rangoli: muddled colors.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBambooFlute(GameState s, int perfect) {
        if (s.month - s.lastBambooFluteMonth < 3) return ActionResult.fail(s, "Bamboo flute cooldown 3 months.");
        s.lastBambooFluteMonth = s.month;
        s.bambooFlutesCarved += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪈 Bamboo flute: every note sings true.");
        } else if (perfect >= 2) {
            addNews(s, "🪈 Bamboo flute: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪈 Bamboo flute: split lengthwise.");
        }
        return ActionResult.ok(s);
    }

    // Round 142 — interactive minigames

    public static ActionResult resolveSaltPan(GameState s, int perfect) {
        if (s.month - s.lastSaltPanMonth < 2) return ActionResult.fail(s, "Salt pan cooldown 2 months.");
        s.lastSaltPanMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🧂 Salt pan: pristine crystals ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧂 Salt pan: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧂 Salt pan: muddy mix.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePigmentMixer(GameState s, int perfect) {
        if (s.month - s.lastPigmentMixerMonth < 2) return ActionResult.fail(s, "Pigment cooldown 2 months.");
        s.lastPigmentMixerMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🎨 Pigment mixer: every shade vivid.");
        } else if (perfect >= 2) {
            addNews(s, "🎨 Pigment mixer: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎨 Pigment mixer: colors muddied.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoffeePlant(GameState s, int perfect) {
        if (s.month - s.lastCoffeePlantMonth < 3) return ActionResult.fail(s, "Coffee plantation cooldown 3 months.");
        s.lastCoffeePlantMonth = s.month;
        long revenue = perfect * 200_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "☕ Coffee plantation: specialty grade ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "☕ Coffee plantation: " + perfect + "/4 right.");
        } else {
            addNews(s, "☕ Coffee plantation: cherries left to mold.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSoapMaker(GameState s, int score) {
        if (s.month - s.lastSoapMakerMonth < 2) return ActionResult.fail(s, "Soap maker cooldown 2 months.");
        s.lastSoapMakerMonth = s.month;
        s.soapBarsMade += 3;
        long revenue = score * 80_000L;
        s.player().treasury += revenue;
        if (score >= 8) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
            addNews(s, "🛁 Soap maker: spa-quality bars sell out ($" + (revenue / 1000) + "K).");
        } else if (score >= 4) {
            addNews(s, "🛁 Soap maker: useful (" + score + "/10).");
        } else {
            addNews(s, "🛁 Soap maker: botanicals didn't blend.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBananaLeaf(GameState s, int perfect) {
        if (s.month - s.lastBananaLeafMonth < 2) return ActionResult.fail(s, "Banana leaf cooldown 2 months.");
        s.lastBananaLeafMonth = s.month;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🍌 Banana leaf plates: every meal served in tradition.");
        } else if (perfect >= 2) {
            addNews(s, "🍌 Banana leaf plates: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍌 Banana leaf plates: leaves tore.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHenna(GameState s, int perfect) {
        if (s.month - s.lastHennaMonth < 2) return ActionResult.fail(s, "Henna cooldown 2 months.");
        s.lastHennaMonth = s.month;
        s.hennaArtists++;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🤲 Henna: bridal patterns dazzle.");
        } else if (perfect >= 2) {
            addNews(s, "🤲 Henna: " + perfect + "/4 right.");
        } else {
            addNews(s, "🤲 Henna: pattern smudged.");
        }
        return ActionResult.ok(s);
    }

    // Round 143 — interactive minigames

    public static ActionResult resolveCottonSpin(GameState s, int perfect) {
        if (s.month - s.lastCottonSpinMonth < 2) return ActionResult.fail(s, "Cotton spinning cooldown 2 months.");
        s.lastCottonSpinMonth = s.month;
        s.cottonSpunBales += perfect;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🧵 Cotton spinning: every spindle full ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧵 Cotton spinning: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧵 Cotton spinning: yarn snapped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTofuMaker(GameState s, int perfect) {
        if (s.month - s.lastTofuMakerMonth < 2) return ActionResult.fail(s, "Tofu cooldown 2 months.");
        s.lastTofuMakerMonth = s.month;
        long revenue = perfect * 110_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🥡 Tofu maker: silky texture, sold out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥡 Tofu maker: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥡 Tofu maker: curds crumbled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMangoPickle(GameState s, int perfect) {
        if (s.month - s.lastMangoPickleMonth < 2) return ActionResult.fail(s, "Mango pickle cooldown 2 months.");
        s.lastMangoPickleMonth = s.month;
        long revenue = perfect * 140_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🥭 Mango pickle: heirloom jars sell out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥭 Mango pickle: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥭 Mango pickle: fermented wrong.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMochiMaker(GameState s, int perfect) {
        if (s.month - s.lastMochiMakerMonth < 2) return ActionResult.fail(s, "Mochi cooldown 2 months.");
        s.lastMochiMakerMonth = s.month;
        long revenue = perfect * 120_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍡 Mochi maker: chewy perfection ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍡 Mochi maker: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍡 Mochi maker: too sticky.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGlassBangle(GameState s, int perfect) {
        if (s.month - s.lastGlassBangleMonth < 3) return ActionResult.fail(s, "Glass bangle cooldown 3 months.");
        s.lastGlassBangleMonth = s.month;
        long revenue = perfect * 180_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "💍 Glass bangle: chime-bright sets ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "💍 Glass bangle: " + perfect + "/4 right.");
        } else {
            addNews(s, "💍 Glass bangle: cracked on cooling.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTinLantern(GameState s, int perfect) {
        if (s.month - s.lastTinLanternMonth < 2) return ActionResult.fail(s, "Tin lantern cooldown 2 months.");
        s.lastTinLanternMonth = s.month;
        s.tinLanternsForged += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🪔 Tin lanterns: every panel glows.");
        } else if (perfect >= 2) {
            addNews(s, "🪔 Tin lanterns: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪔 Tin lanterns: joints leak light.");
        }
        return ActionResult.ok(s);
    }

    // Round 144 — interactive minigames

    public static ActionResult resolveWagonWheel(GameState s, int perfect) {
        if (s.month - s.lastWagonWheelMonth < 3) return ActionResult.fail(s, "Wagon wheel cooldown 3 months.");
        s.lastWagonWheelMonth = s.month;
        s.wagonWheelsForged += perfect;
        long revenue = perfect * 130_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🛞 Wagon wheels: every rim true ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛞 Wagon wheels: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛞 Wagon wheels: spokes warped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveToyBoat(GameState s, int perfect) {
        if (s.month - s.lastToyBoatMonth < 2) return ActionResult.fail(s, "Toy boat cooldown 2 months.");
        s.lastToyBoatMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "⛵ Toy boats: kids race them in the pond ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "⛵ Toy boats: " + perfect + "/4 right.");
        } else {
            addNews(s, "⛵ Toy boats: capsized in tests.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveKiteWorkshop(GameState s, int perfect) {
        if (s.month - s.lastKiteWorkshopMonth < 2) return ActionResult.fail(s, "Kite workshop cooldown 2 months.");
        s.lastKiteWorkshopMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪁 Kite workshop: skies full of color ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪁 Kite workshop: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪁 Kite workshop: bowstring snapped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCardamom(GameState s, int perfect) {
        if (s.month - s.lastCardamomMonth < 3) return ActionResult.fail(s, "Cardamom cooldown 3 months.");
        s.lastCardamomMonth = s.month;
        long revenue = perfect * 220_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.biodiversityIndex = clamp(s.biodiversityIndex + 1, 0, 100);
            addNews(s, "🌶 Cardamom: fragrant pods sell premium ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌶 Cardamom: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌶 Cardamom: pods empty.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMosaicTile(GameState s, int perfect) {
        if (s.month - s.lastMosaicTileMonth < 3) return ActionResult.fail(s, "Mosaic tile cooldown 3 months.");
        s.lastMosaicTileMonth = s.month;
        s.mosaicPanelsLaid += perfect;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            s.tourismLevel = clamp(s.tourismLevel + 1, 0, 100);
            addNews(s, "🟨 Mosaic tile floor: foot traffic admires the pattern.");
        } else if (perfect >= 2) {
            addNews(s, "🟨 Mosaic tile: " + perfect + "/4 right.");
        } else {
            addNews(s, "🟨 Mosaic tile: panels cracked.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePomegranate(GameState s, int perfect) {
        if (s.month - s.lastPomegranateMonth < 2) return ActionResult.fail(s, "Pomegranate cooldown 2 months.");
        s.lastPomegranateMonth = s.month;
        long revenue = perfect * 130_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.lifestyleHealth = clamp(s.lifestyleHealth + 1, 0, 100);
            addNews(s, "🍎 Pomegranate press: ruby juice flows ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍎 Pomegranate press: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍎 Pomegranate press: bitter rind in juice.");
        }
        return ActionResult.ok(s);
    }

    // Round 145 — interactive minigames

    public static ActionResult resolveJasmineGarland(GameState s, int perfect) {
        if (s.month - s.lastJasmineGarlandMonth < 2) return ActionResult.fail(s, "Jasmine garland cooldown 2 months.");
        s.lastJasmineGarlandMonth = s.month;
        s.jasmineGarlandsSold += perfect;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.religiousHarmony = clamp(s.religiousHarmony + 1, 0, 100);
            addNews(s, "🌼 Jasmine garlands: fragrance fills the street ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌼 Jasmine garlands: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌼 Jasmine garlands: petals wilted.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTablaMaker(GameState s, int perfect) {
        if (s.month - s.lastTablaMakerMonth < 3) return ActionResult.fail(s, "Tabla maker cooldown 3 months.");
        s.lastTablaMakerMonth = s.month;
        if (perfect >= 4) {
            s.artsSceneLevel = Math.min(3, s.artsSceneLevel + 1);
            addNews(s, "🪘 Tabla: ringing crisp tones.");
        } else if (perfect >= 2) {
            addNews(s, "🪘 Tabla: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪘 Tabla: bayan dull.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCandleDip(GameState s, int perfect) {
        if (s.month - s.lastCandleDipMonth < 2) return ActionResult.fail(s, "Candle dip cooldown 2 months.");
        s.lastCandleDipMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🕯 Candle dipper: every taper even ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🕯 Candle dipper: " + perfect + "/4 right.");
        } else {
            addNews(s, "🕯 Candle dipper: lumpy candles.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAlmondConf(GameState s, int perfect) {
        if (s.month - s.lastAlmondConfMonth < 2) return ActionResult.fail(s, "Almond confectioner cooldown 2 months.");
        s.lastAlmondConfMonth = s.month;
        long revenue = perfect * 150_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌰 Almond confectionery: rich barfi sells out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌰 Almond confectionery: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌰 Almond confectionery: grainy texture.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWalnutCrack(GameState s, int perfect) {
        if (s.month - s.lastWalnutCrackMonth < 2) return ActionResult.fail(s, "Walnut cracker cooldown 2 months.");
        s.lastWalnutCrackMonth = s.month;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🥜 Walnut cracker: grade A halves command top price ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥜 Walnut cracker: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥜 Walnut cracker: too many crumbs.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCarrom(GameState s, int wins) {
        if (s.month - s.lastCarromMonth < 2) return ActionResult.fail(s, "Carrom cooldown 2 months.");
        s.lastCarromMonth = s.month;
        if (wins >= 2) {
            s.carromTitles++;
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🎯 Carrom: " + wins + "/3 — striker champion!");
        } else if (wins == 1) {
            addNews(s, "🎯 Carrom: 1/3.");
        } else {
            addNews(s, "🎯 Carrom: queen never pocketed.");
        }
        return ActionResult.ok(s);
    }

    // Round 146 — interactive minigames

    public static ActionResult resolveToyTrain(GameState s, int perfect) {
        if (s.month - s.lastToyTrainMonth < 2) return ActionResult.fail(s, "Toy train cooldown 2 months.");
        s.lastToyTrainMonth = s.month;
        s.toyTrainsCarved += perfect;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🚂 Toy trains: kids' eyes light up ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚂 Toy trains: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚂 Toy trains: wheels stuck.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGarlicPlait(GameState s, int perfect) {
        if (s.month - s.lastGarlicPlaitMonth < 2) return ActionResult.fail(s, "Garlic plait cooldown 2 months.");
        s.lastGarlicPlaitMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🧄 Garlic plaits: kitchens everywhere take them ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧄 Garlic plaits: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧄 Garlic plaits: bulbs fell off.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveToyBow(GameState s, int perfect) {
        if (s.month - s.lastToyBowMonth < 2) return ActionResult.fail(s, "Toy bow cooldown 2 months.");
        s.lastToyBowMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            addNews(s, "🏹 Toy bows: every kid wants one ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🏹 Toy bows: " + perfect + "/4 right.");
        } else {
            addNews(s, "🏹 Toy bows: strings snapped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBhajiStand(GameState s, int perfect) {
        if (s.month - s.lastBhajiStandMonth < 2) return ActionResult.fail(s, "Bhaji stand cooldown 2 months.");
        s.lastBhajiStandMonth = s.month;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧅 Bhaji stand: crispy goodness sells out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧅 Bhaji stand: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧅 Bhaji stand: oil scorched.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCompassMaker(GameState s, int perfect) {
        if (s.month - s.lastCompassMakerMonth < 3) return ActionResult.fail(s, "Compass maker cooldown 3 months.");
        s.lastCompassMakerMonth = s.month;
        long revenue = perfect * 200_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.industrialIndex = clamp(s.industrialIndex + 1, 0, 100);
            addNews(s, "🧭 Compass maker: sailors swear by them ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧭 Compass maker: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧭 Compass maker: needles sluggish.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveIdliStand(GameState s, int perfect) {
        if (s.month - s.lastIdliStandMonth < 2) return ActionResult.fail(s, "Idli stand cooldown 2 months.");
        s.lastIdliStandMonth = s.month;
        s.idliServingsSold += 3;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍛 Idli sambar: classic breakfast nailed ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍛 Idli sambar: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍛 Idli sambar: batter under-fermented.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePickleJar(GameState s, int perfect) {
        if (s.month - s.lastPickleJarMonth < 2) return ActionResult.fail(s, "Pickle cellar cooldown 2 months.");
        s.lastPickleJarMonth = s.month;
        s.pickleJarsSealed += 4;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥒 Pickle jars: tangy, spicy, perfectly sealed ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥒 Pickle jars: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥒 Pickle jars: brine too weak.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePatangKite(GameState s, int perfect) {
        if (s.month - s.lastPatangKiteMonth < 2) return ActionResult.fail(s, "Patang shop cooldown 2 months.");
        s.lastPatangKiteMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪁 Patang kites: skies full of color ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪁 Patang kites: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪁 Patang kites: strings snapped on takeoff.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBhuttaRoast(GameState s, int perfect) {
        if (s.month - s.lastBhuttaRoastMonth < 2) return ActionResult.fail(s, "Bhutta stand cooldown 2 months.");
        s.lastBhuttaRoastMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌽 Bhutta roast: charred just right, lemon-chili pop ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌽 Bhutta roast: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌽 Bhutta roast: coals went cold.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDiyaPainter(GameState s, int perfect) {
        if (s.month - s.lastDiyaPainterMonth < 2) return ActionResult.fail(s, "Diya workshop cooldown 2 months.");
        s.lastDiyaPainterMonth = s.month;
        s.diyasPainted += 6;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪔 Diya painter: festival lamps glow bright ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪔 Diya painter: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪔 Diya painter: paint smudged.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAamrasPress(GameState s, int perfect) {
        if (s.month - s.lastAamrasPressMonth < 2) return ActionResult.fail(s, "Aamras press cooldown 2 months.");
        s.lastAamrasPressMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥭 Aamras press: golden pulp, silky smooth ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥭 Aamras press: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥭 Aamras press: mangoes still too firm.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveKhadiSpin(GameState s, int perfect) {
        if (s.month - s.lastKhadiSpinMonth < 2) return ActionResult.fail(s, "Khadi spinner cooldown 2 months.");
        s.lastKhadiSpinMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧶 Khadi spinner: even yarn, tight skeins ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧶 Khadi spinner: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧶 Khadi spinner: thread kept snapping.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSunflower(GameState s, int perfect) {
        if (s.month - s.lastSunflowerMonth < 2) return ActionResult.fail(s, "Sunflower field cooldown 2 months.");
        s.lastSunflowerMonth = s.month;
        s.sunflowerSeedsHarvested += 5;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌻 Sunflower field: golden harvest ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌻 Sunflower field: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌻 Sunflower field: heads drooped.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChaiCart(GameState s, int perfect) {
        if (s.month - s.lastChaiCartMonth < 2) return ActionResult.fail(s, "Chai cart cooldown 2 months.");
        s.lastChaiCartMonth = s.month;
        s.chaiCupsPoured += 8;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍵 Masala chai cart: queue around the block ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍵 Masala chai cart: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍵 Masala chai cart: brew bitter.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBonsaiTrim(GameState s, int perfect) {
        if (s.month - s.lastBonsaiTrimMonth < 2) return ActionResult.fail(s, "Bonsai studio cooldown 2 months.");
        s.lastBonsaiTrimMonth = s.month;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪴 Bonsai trim: collectors pay top yen ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪴 Bonsai trim: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪴 Bonsai trim: shape went lopsided.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveChestnutRoast(GameState s, int perfect) {
        if (s.month - s.lastChestnutRoastMonth < 2) return ActionResult.fail(s, "Chestnut cart cooldown 2 months.");
        s.lastChestnutRoastMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌰 Chestnut cart: warm paper cones sell out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌰 Chestnut cart: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌰 Chestnut cart: shells exploded on the pan.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSaladBar(GameState s, int perfect) {
        if (s.month - s.lastSaladBarMonth < 2) return ActionResult.fail(s, "Salad bar cooldown 2 months.");
        s.lastSaladBarMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥗 Salad bar: crisp, bright, plated like art ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥗 Salad bar: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥗 Salad bar: lettuce went limp.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTablaTune(GameState s, int perfect) {
        if (s.month - s.lastTablaTuneMonth < 2) return ActionResult.fail(s, "Tabla tuner cooldown 2 months.");
        s.lastTablaTuneMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪘 Tabla tuner: pitch crystalline ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪘 Tabla tuner: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪘 Tabla tuner: head sounds dull.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHoneyHive(GameState s, int perfect) {
        if (s.month - s.lastHoneyHiveMonth < 2) return ActionResult.fail(s, "Apiary cooldown 2 months.");
        s.lastHoneyHiveMonth = s.month;
        s.honeyJarsSpun += 4;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍯 Honey hive: jars glow amber ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍯 Honey hive: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍯 Honey hive: bees agitated, yield poor.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMintFarm(GameState s, int perfect) {
        if (s.month - s.lastMintFarmMonth < 2) return ActionResult.fail(s, "Mint farm cooldown 2 months.");
        s.lastMintFarmMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌿 Mint farm: fresh bunches sold out ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌿 Mint farm: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌿 Mint farm: leaves bolted to flower.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePretzel(GameState s, int perfect) {
        if (s.month - s.lastPretzelMonth < 2) return ActionResult.fail(s, "Pretzel bakery cooldown 2 months.");
        s.lastPretzelMonth = s.month;
        s.pretzelsTwisted += 6;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🥨 Pretzel bakery: golden, glossy twists ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🥨 Pretzel bakery: " + perfect + "/4 right.");
        } else {
            addNews(s, "🥨 Pretzel bakery: dough tore on the twist.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVineyard(GameState s, int perfect) {
        if (s.month - s.lastVineyardMonth < 2) return ActionResult.fail(s, "Vineyard cooldown 2 months.");
        s.lastVineyardMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🍇 Vineyard juice: barrels brimming ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🍇 Vineyard: " + perfect + "/4 right.");
        } else {
            addNews(s, "🍇 Vineyard: late frost hurt the crush.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCactusNursery(GameState s, int perfect) {
        if (s.month - s.lastCactusNurseryMonth < 2) return ActionResult.fail(s, "Cactus nursery cooldown 2 months.");
        s.lastCactusNurseryMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌵 Cactus nursery: tidy rows of spines ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌵 Cactus nursery: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌵 Cactus nursery: overwatered, root rot.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTeapotPaint(GameState s, int perfect) {
        if (s.month - s.lastTeapotPaintMonth < 2) return ActionResult.fail(s, "Teapot studio cooldown 2 months.");
        s.lastTeapotPaintMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🫖 Teapot painter: collectors snap them up ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🫖 Teapot painter: " + perfect + "/4 right.");
        } else {
            addNews(s, "🫖 Teapot painter: kiln crack ruined the batch.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTrafficSignal(GameState s, int perfect) {
        if (s.month - s.lastTrafficSignalMonth < 2) return ActionResult.fail(s, "Signal control cooldown 2 months.");
        s.lastTrafficSignalMonth = s.month;
        s.trafficSignalsTuned += 4;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚦 Signal sweep: rush-hour grid flowing ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚦 Signal sweep: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚦 Signal sweep: gridlock across downtown.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVolcanoWatch(GameState s, int perfect) {
        if (s.month - s.lastVolcanoWatchMonth < 2) return ActionResult.fail(s, "Volcano watch cooldown 2 months.");
        s.lastVolcanoWatchMonth = s.month;
        long revenue = perfect * 60_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🌋 Volcano watch: timely evacuation drilled ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌋 Volcano watch: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🌋 Volcano watch: sensors misread the swarm.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMuseumCurator(GameState s, int perfect) {
        if (s.month - s.lastMuseumCuratorMonth < 2) return ActionResult.fail(s, "Curator cooldown 2 months.");
        s.lastMuseumCuratorMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🏛 Museum curator: rave reviews for the new wing ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🏛 Museum curator: " + perfect + "/4 right.");
        } else {
            addNews(s, "🏛 Museum curator: critics panned the layout.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFountainRestore(GameState s, int perfect) {
        if (s.month - s.lastFountainRestoreMonth < 2) return ActionResult.fail(s, "Fountain crew cooldown 2 months.");
        s.lastFountainRestoreMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "⛲ Plaza fountain: jets dancing again ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "⛲ Plaza fountain: " + perfect + "/4 right.");
        } else {
            addNews(s, "⛲ Plaza fountain: nozzles clogged, basin empty.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFerrisWheel(GameState s, int perfect) {
        if (s.month - s.lastFerrisWheelMonth < 2) return ActionResult.fail(s, "Ferris wheel cooldown 2 months.");
        s.lastFerrisWheelMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎡 Ferris wheel: smooth turns, riders smiling ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🎡 Ferris wheel: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎡 Ferris wheel: gearbox shuddered, ride closed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePlanetarium(GameState s, int perfect) {
        if (s.month - s.lastPlanetariumMonth < 2) return ActionResult.fail(s, "Planetarium cooldown 2 months.");
        s.lastPlanetariumMonth = s.month;
        s.planetariumShowsRun += 1;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪐 Planetarium show: standing ovation ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪐 Planetarium show: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪐 Planetarium show: projector misaligned, refunds issued.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMetroDispatch(GameState s, int perfect) {
        if (s.month - s.lastMetroDispatchMonth < 2) return ActionResult.fail(s, "Metro dispatch cooldown 2 months.");
        s.lastMetroDispatchMonth = s.month;
        s.metroTrainsDispatched += 4;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚇 Metro dispatch: trains on the second ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚇 Metro dispatch: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚇 Metro dispatch: platforms overflowing.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFireBrigade(GameState s, int perfect) {
        if (s.month - s.lastFireBrigadeMonth < 2) return ActionResult.fail(s, "Brigade drill cooldown 2 months.");
        s.lastFireBrigadeMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚒 Fire brigade drill: textbook response ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚒 Fire brigade drill: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚒 Fire brigade drill: slow off the truck.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWeatherBalloon(GameState s, int perfect) {
        if (s.month - s.lastWeatherBalloonMonth < 2) return ActionResult.fail(s, "Weather balloon cooldown 2 months.");
        s.lastWeatherBalloonMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎈 Weather balloon: clean sonde data ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🎈 Weather balloon: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎈 Weather balloon: lost signal at 12 km.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCraneOp(GameState s, int perfect) {
        if (s.month - s.lastCraneOpMonth < 2) return ActionResult.fail(s, "Crane crew cooldown 2 months.");
        s.lastCraneOpMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🏗 Crane lift: steel set on the dot ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🏗 Crane lift: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🏗 Crane lift: load swung into scaffolding.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBikeShare(GameState s, int perfect) {
        if (s.month - s.lastBikeShareMonth < 2) return ActionResult.fail(s, "Bike share cooldown 2 months.");
        s.lastBikeShareMonth = s.month;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚲 Bike share rebalance: every dock has a bike ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚲 Bike share rebalance: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚲 Bike share rebalance: half the racks empty.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMountainRescue(GameState s, int perfect) {
        if (s.month - s.lastMountainRescueMonth < 2) return ActionResult.fail(s, "Rescue squad cooldown 2 months.");
        s.lastMountainRescueMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "⛰ Mountain rescue: all hikers home safe ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "⛰ Mountain rescue: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "⛰ Mountain rescue: team turned back at the col.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAuroraForecast(GameState s, int perfect) {
        if (s.month - s.lastAuroraForecastMonth < 2) return ActionResult.fail(s, "Aurora forecast cooldown 2 months.");
        s.lastAuroraForecastMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌌 Aurora forecast: skies lit up on cue ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌌 Aurora forecast: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌌 Aurora forecast: missed the substorm window.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCanalLock(GameState s, int perfect) {
        if (s.month - s.lastCanalLockMonth < 2) return ActionResult.fail(s, "Lock keeper cooldown 2 months.");
        s.lastCanalLockMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛶 Canal lock: barges through without delay ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛶 Canal lock: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛶 Canal lock: barge bumped the gate.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRadioStation(GameState s, int perfect) {
        if (s.month - s.lastRadioStationMonth < 2) return ActionResult.fail(s, "Radio station cooldown 2 months.");
        s.lastRadioStationMonth = s.month;
        s.radioBroadcasts += 1;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "📻 Radio station: top of the dial all evening ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "📻 Radio station: " + perfect + "/4 right.");
        } else {
            addNews(s, "📻 Radio station: dead air during prime hour.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveZooKeeper(GameState s, int perfect) {
        if (s.month - s.lastZooKeeperMonth < 2) return ActionResult.fail(s, "Zoo rounds cooldown 2 months.");
        s.lastZooKeeperMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🦒 Zoo rounds: every habitat thriving ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🦒 Zoo rounds: " + perfect + "/4 right.");
        } else {
            addNews(s, "🦒 Zoo rounds: keepers ran out of time.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTsunamiSiren(GameState s, int perfect) {
        if (s.month - s.lastTsunamiSirenMonth < 2) return ActionResult.fail(s, "Siren drill cooldown 2 months.");
        s.lastTsunamiSirenMonth = s.month;
        s.sirenDrillsPassed += 1;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🌊 Tsunami siren drill: coast cleared in minutes ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌊 Tsunami siren drill: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🌊 Tsunami siren drill: confusion on the beachfront.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCathedral(GameState s, int perfect) {
        if (s.month - s.lastCathedralMonth < 2) return ActionResult.fail(s, "Cathedral works cooldown 2 months.");
        s.lastCathedralMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "⛪ Cathedral restoration: nave gleaming ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "⛪ Cathedral restoration: " + perfect + "/4 right.");
        } else {
            addNews(s, "⛪ Cathedral restoration: scaffolding came down too early.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAirAmbulance(GameState s, int perfect) {
        if (s.month - s.lastAirAmbulanceMonth < 2) return ActionResult.fail(s, "Air ambulance cooldown 2 months.");
        s.lastAirAmbulanceMonth = s.month;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚁 Air ambulance: patient on the table inside the hour ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚁 Air ambulance: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚁 Air ambulance: rotor wash blew the LZ.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTractorMech(GameState s, int perfect) {
        if (s.month - s.lastTractorMechMonth < 2) return ActionResult.fail(s, "Tractor shop cooldown 2 months.");
        s.lastTractorMechMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚜 Tractor shop: harvest fleet rolling again ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚜 Tractor shop: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚜 Tractor shop: head gasket blew on the test loop.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMonsoonDrain(GameState s, int perfect) {
        if (s.month - s.lastMonsoonDrainMonth < 2) return ActionResult.fail(s, "Drainage crew cooldown 2 months.");
        s.lastMonsoonDrainMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🌧 Monsoon drains: streets dry by noon ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌧 Monsoon drains: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🌧 Monsoon drains: knee-deep at the underpass.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSnowPlow(GameState s, int perfect) {
        if (s.month - s.lastSnowPlowMonth < 2) return ActionResult.fail(s, "Snow plow cooldown 2 months.");
        s.lastSnowPlowMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛻 Snow plow route: arterials cleared by sunrise ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛻 Snow plow route: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛻 Snow plow route: school buses stuck in slush.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWindowGlaze(GameState s, int perfect) {
        if (s.month - s.lastWindowGlazeMonth < 2) return ActionResult.fail(s, "Glazier cooldown 2 months.");
        s.lastWindowGlazeMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪟 Window glazier: panes set flush, no whistles ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪟 Window glazier: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪟 Window glazier: pane cracked on the fit.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOpenMic(GameState s, int perfect) {
        if (s.month - s.lastOpenMicMonth < 2) return ActionResult.fail(s, "Open mic cooldown 2 months.");
        s.lastOpenMicMonth = s.month;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎤 Open mic: packed house, standing O ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🎤 Open mic: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎤 Open mic: feedback squealed all night.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePaleoDig(GameState s, int perfect) {
        if (s.month - s.lastPaleoDigMonth < 2) return ActionResult.fail(s, "Paleo dig cooldown 2 months.");
        s.lastPaleoDigMonth = s.month;
        s.fossilsRecovered += 2;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🦴 Paleo dig: intact specimen jacketed ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🦴 Paleo dig: " + perfect + "/4 right.");
        } else {
            addNews(s, "🦴 Paleo dig: bone shattered under the pick.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHarborPilot(GameState s, int perfect) {
        if (s.month - s.lastHarborPilotMonth < 2) return ActionResult.fail(s, "Harbor pilot cooldown 2 months.");
        s.lastHarborPilotMonth = s.month;
        s.shipsPiloted += 2;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚢 Harbor pilot: container ship in without a scrape ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚢 Harbor pilot: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚢 Harbor pilot: ship grounded on the bar.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePollinator(GameState s, int perfect) {
        if (s.month - s.lastPollinatorMonth < 2) return ActionResult.fail(s, "Sanctuary cooldown 2 months.");
        s.lastPollinatorMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🐝 Pollinator sanctuary: bees and butterflies thriving ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🐝 Pollinator sanctuary: " + perfect + "/4 right.");
        } else {
            addNews(s, "🐝 Pollinator sanctuary: weed-killer drift killed the patch.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStationMaster(GameState s, int perfect) {
        if (s.month - s.lastStationMasterMonth < 2) return ActionResult.fail(s, "Station master cooldown 2 months.");
        s.lastStationMasterMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚉 Station master: every train on the board ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚉 Station master: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚉 Station master: missed connection chaos.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveClimbingWall(GameState s, int perfect) {
        if (s.month - s.lastClimbingWallMonth < 2) return ActionResult.fail(s, "Climb gym cooldown 2 months.");
        s.lastClimbingWallMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧗 Climbing gym: new routes packed with climbers ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧗 Climbing gym: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧗 Climbing gym: hold spun on a sender, route closed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveHeritageWall(GameState s, int perfect) {
        if (s.month - s.lastHeritageWallMonth < 2) return ActionResult.fail(s, "Heritage wall cooldown 2 months.");
        s.lastHeritageWallMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛡 Heritage wall: parapets stable again ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛡 Heritage wall: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛡 Heritage wall: wrong mortar caused spalling.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTailorShop(GameState s, int perfect) {
        if (s.month - s.lastTailorShopMonth < 2) return ActionResult.fail(s, "Tailor shop cooldown 2 months.");
        s.lastTailorShopMonth = s.month;
        s.garmentsStitched += 3;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪡 Tailor shop: bespoke fits, repeat orders ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪡 Tailor shop: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪡 Tailor shop: seam puckered, customer refused.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCometWatch(GameState s, int perfect) {
        if (s.month - s.lastCometWatchMonth < 2) return ActionResult.fail(s, "Comet watch cooldown 2 months.");
        s.lastCometWatchMonth = s.month;
        s.cometsImaged += 1;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛰 Comet watch: tail photographed sharp ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛰 Comet watch: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛰 Comet watch: clouded out, ephemeris stale.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCarousel(GameState s, int perfect) {
        if (s.month - s.lastCarouselMonth < 2) return ActionResult.fail(s, "Carousel cooldown 2 months.");
        s.lastCarouselMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎠 Carousel restored: gilded horses spinning ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🎠 Carousel: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎠 Carousel: brass rail snapped at the opening.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveLighthouse(GameState s, int perfect) {
        if (s.month - s.lastLighthouseMonth < 2) return ActionResult.fail(s, "Lighthouse cooldown 2 months.");
        s.lastLighthouseMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🗼 Lighthouse keeper: beam steady all night ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🗼 Lighthouse keeper: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🗼 Lighthouse keeper: lamp dark, fishing boat lost the channel.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTurtleHatchery(GameState s, int perfect) {
        if (s.month - s.lastTurtleHatcheryMonth < 2) return ActionResult.fail(s, "Hatchery cooldown 2 months.");
        s.lastTurtleHatcheryMonth = s.month;
        s.hatchlingsReleased += 25;
        long revenue = perfect * 60_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🐢 Hatchery: hatchlings on the wave ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🐢 Hatchery: " + perfect + "/4 right.");
        } else {
            addNews(s, "🐢 Hatchery: gulls took the run.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveForensics(GameState s, int perfect) {
        if (s.month - s.lastForensicsMonth < 2) return ActionResult.fail(s, "Forensics lab cooldown 2 months.");
        s.lastForensicsMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧪 Forensics lab: case closed at first hearing ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧪 Forensics lab: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧪 Forensics lab: chain of custody broken.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAutoRickshaw(GameState s, int perfect) {
        if (s.month - s.lastAutoRickshawMonth < 2) return ActionResult.fail(s, "Auto stand cooldown 2 months.");
        s.lastAutoRickshawMonth = s.month;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛺 Auto rickshaws: meters clean, riders happy ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛺 Auto rickshaws: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛺 Auto rickshaws: fare disputes flared at the stand.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBirdRescue(GameState s, int perfect) {
        if (s.month - s.lastBirdRescueMonth < 2) return ActionResult.fail(s, "Bird rescue cooldown 2 months.");
        s.lastBirdRescueMonth = s.month;
        s.birdsReleased += 3;
        long revenue = perfect * 60_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪺 Bird rescue: flock back on the wing ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪺 Bird rescue: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪺 Bird rescue: bird-flu scare, aviary quarantined.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRefugeeCamp(GameState s, int perfect) {
        if (s.month - s.lastRefugeeCampMonth < 2) return ActionResult.fail(s, "Camp logistics cooldown 2 months.");
        s.lastRefugeeCampMonth = s.month;
        long revenue = perfect * 55_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "⛺ Aid camp: shelter for thousands by nightfall ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "⛺ Aid camp: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "⛺ Aid camp: queues for water past midnight.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTempleRestore(GameState s, int perfect) {
        if (s.month - s.lastTempleRestoreMonth < 2) return ActionResult.fail(s, "Temple works cooldown 2 months.");
        s.lastTempleRestoreMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛕 Temple restored: gopuram glowing for the festival ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛕 Temple restored: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛕 Temple restored: wrong pigment, repaint ordered.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMirrorMaze(GameState s, int perfect) {
        if (s.month - s.lastMirrorMazeMonth < 2) return ActionResult.fail(s, "Mirror maze cooldown 2 months.");
        s.lastMirrorMazeMonth = s.month;
        s.mirrorPanelsHung += 6;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪞 Mirror maze: queue around the carnival ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪞 Mirror maze: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪞 Mirror maze: a panel cracked, route closed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRiverboat(GameState s, int perfect) {
        if (s.month - s.lastRiverboatMonth < 2) return ActionResult.fail(s, "Riverboat cooldown 2 months.");
        s.lastRiverboatMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚤 Riverboat: passengers on time at the lower landing ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚤 Riverboat: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚤 Riverboat: ran aground on a sandbar.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveArchiveVault(GameState s, int perfect) {
        if (s.month - s.lastArchiveVaultMonth < 2) return ActionResult.fail(s, "Archive vault cooldown 2 months.");
        s.lastArchiveVaultMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "📚 Archive vault: historical records preserved ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "📚 Archive vault: " + perfect + "/4 right.");
        } else {
            addNews(s, "📚 Archive vault: a folio crumbled at the bench.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTireShop(GameState s, int perfect) {
        if (s.month - s.lastTireShopMonth < 2) return ActionResult.fail(s, "Tire shop cooldown 2 months.");
        s.lastTireShopMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🛞 Tire shop: smooth ride out the bay ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛞 Tire shop: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛞 Tire shop: vibration came back at 60 mph.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStormChaser(GameState s, int perfect) {
        if (s.month - s.lastStormChaserMonth < 2) return ActionResult.fail(s, "Storm chase cooldown 2 months.");
        s.lastStormChaserMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🌪 Storm chase: tornado warned 12 minutes ahead ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌪 Storm chase: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🌪 Storm chase: missed the meso-cyclone shift.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveWindTunnel(GameState s, int perfect) {
        if (s.month - s.lastWindTunnelMonth < 2) return ActionResult.fail(s, "Wind tunnel cooldown 2 months.");
        s.lastWindTunnelMonth = s.month;
        s.wtRunsLogged += 1;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌬 Wind tunnel: clean polar curves ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌬 Wind tunnel: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌬 Wind tunnel: model shed a tab in the test section.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDentalCamp(GameState s, int perfect) {
        if (s.month - s.lastDentalCampMonth < 2) return ActionResult.fail(s, "Dental camp cooldown 2 months.");
        s.lastDentalCampMonth = s.month;
        s.teethTreated += 30;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🦷 Dental camp: village smiles brighter ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🦷 Dental camp: " + perfect + "/4 right.");
        } else {
            addNews(s, "🦷 Dental camp: queues went home unseen.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRecycling(GameState s, int perfect) {
        if (s.month - s.lastRecyclingMonth < 2) return ActionResult.fail(s, "Recycling center cooldown 2 months.");
        s.lastRecyclingMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "♻ Recycling center: trucks rolled out full ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "♻ Recycling center: " + perfect + "/4 right.");
        } else {
            addNews(s, "♻ Recycling center: contaminated bale rejected.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePothole(GameState s, int perfect) {
        if (s.month - s.lastPotholeMonth < 2) return ActionResult.fail(s, "Pothole crew cooldown 2 months.");
        s.lastPotholeMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🚧 Pothole patrol: smooth arterials again ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚧 Pothole patrol: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚧 Pothole patrol: patches popped out by week's end.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveOptician(GameState s, int perfect) {
        if (s.month - s.lastOpticianMonth < 2) return ActionResult.fail(s, "Optician clinic cooldown 2 months.");
        s.lastOpticianMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "👓 Optician clinic: school kids reading the board ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "👓 Optician clinic: " + perfect + "/4 right.");
        } else {
            addNews(s, "👓 Optician clinic: prescriptions came back wrong.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFilmSet(GameState s, int perfect) {
        if (s.month - s.lastFilmSetMonth < 2) return ActionResult.fail(s, "Film set cooldown 2 months.");
        s.lastFilmSetMonth = s.month;
        s.filmTakesShot += 4;
        long revenue = perfect * 100_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🎬 Film set: producer printed every take ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🎬 Film set: " + perfect + "/4 right.");
        } else {
            addNews(s, "🎬 Film set: continuity gaffe, reshoot needed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMountedPolice(GameState s, int perfect) {
        if (s.month - s.lastMountedPoliceMonth < 2) return ActionResult.fail(s, "Mounted unit cooldown 2 months.");
        s.lastMountedPoliceMonth = s.month;
        s.patrolsCompleted += 2;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🐎 Mounted patrol: parade route calm ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🐎 Mounted patrol: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🐎 Mounted patrol: horse spooked, sergeant down.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGreenhouse(GameState s, int perfect) {
        if (s.month - s.lastGreenhouseMonth < 2) return ActionResult.fail(s, "Greenhouse cooldown 2 months.");
        s.lastGreenhouseMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪟 Greenhouse: humidity and temp on target ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪟 Greenhouse: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪟 Greenhouse: heat stress wilted the seedlings.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveVeteransHall(GameState s, int perfect) {
        if (s.month - s.lastVeteransHallMonth < 2) return ActionResult.fail(s, "Veterans hall cooldown 2 months.");
        s.lastVeteransHallMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🪖 Veterans hall: pensions cleared, ribbons pinned ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪖 Veterans hall: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🪖 Veterans hall: paperwork backlog made the news.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCensus(GameState s, int perfect) {
        if (s.month - s.lastCensusMonth < 2) return ActionResult.fail(s, "Census drive cooldown 2 months.");
        s.lastCensusMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🏛 Census drive: full coverage in three weeks ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🏛 Census drive: " + perfect + "/4 right.");
        } else {
            addNews(s, "🏛 Census drive: undercounted neighborhood lawsuit looms.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTbm(GameState s, int perfect) {
        if (s.month - s.lastTbmMonth < 2) return ActionResult.fail(s, "TBM crew cooldown 2 months.");
        s.lastTbmMonth = s.month;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚇 Tunnel boring: 80m holed-through this week ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚇 Tunnel boring: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚇 Tunnel boring: cutter head jammed in soft ground.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePolling(GameState s, int perfect) {
        if (s.month - s.lastPollingMonth < 2) return ActionResult.fail(s, "Polling station cooldown 2 months.");
        s.lastPollingMonth = s.month;
        s.ballotsCast += 200;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🗳 Polling station: turnout up, queues short ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🗳 Polling station: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 2, 0, 100);
            addNews(s, "🗳 Polling station: seal contested, recount ordered.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAirTanker(GameState s, int perfect) {
        if (s.month - s.lastAirTankerMonth < 2) return ActionResult.fail(s, "Air tanker cooldown 2 months.");
        s.lastAirTankerMonth = s.month;
        s.dropsCompleted += 3;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🧯 Wildfire tanker: ridgeline saved before sundown ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧯 Wildfire tanker: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🧯 Wildfire tanker: retardant missed the head.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSafetyAudit(GameState s, int perfect) {
        if (s.month - s.lastSafetyAuditMonth < 2) return ActionResult.fail(s, "Safety audit cooldown 2 months.");
        s.lastSafetyAuditMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🦺 Safety audit: zero violations on site ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🦺 Safety audit: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🦺 Safety audit: stop-work order on the tower.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTaxiMedallion(GameState s, int perfect) {
        if (s.month - s.lastTaxiMedallionMonth < 2) return ActionResult.fail(s, "Medallion office cooldown 2 months.");
        s.lastTaxiMedallionMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚖 Medallion office: licensed cabs everywhere ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚖 Medallion office: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚖 Medallion office: bogus license made the paper.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRepairCafe(GameState s, int perfect) {
        if (s.month - s.lastRepairCafeMonth < 2) return ActionResult.fail(s, "Repair café cooldown 2 months.");
        s.lastRepairCafeMonth = s.month;
        s.itemsRepaired += 5;
        long revenue = perfect * 60_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧰 Repair café: heirlooms walking out fixed ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧰 Repair café: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧰 Repair café: lamp went home worse than it came.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTramMaint(GameState s, int perfect) {
        if (s.month - s.lastTramMaintMonth < 2) return ActionResult.fail(s, "Tram maintenance cooldown 2 months.");
        s.lastTramMaintMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚊 Tram tracks: silent running on every line ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚊 Tram tracks: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚊 Tram tracks: derailment in the curve.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCoastGuard(GameState s, int perfect) {
        if (s.month - s.lastCoastGuardMonth < 2) return ActionResult.fail(s, "Cutter cooldown 2 months.");
        s.lastCoastGuardMonth = s.month;
        s.cuttersDeployed += 1;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛟 Coast Guard cutter: clean SAR sweep ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛟 Coast Guard cutter: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🛟 Coast Guard cutter: small craft drifted out of range.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolvePharmacy(GameState s, int perfect) {
        if (s.month - s.lastPharmacyMonth < 2) return ActionResult.fail(s, "Pharmacy cooldown 2 months.");
        s.lastPharmacyMonth = s.month;
        s.prescriptionsFilled += 12;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧪 Pharmacy: scripts out clean, patients counselled ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧪 Pharmacy: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🧪 Pharmacy: mis-dispense flagged at the audit.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDrawbridge(GameState s, int perfect) {
        if (s.month - s.lastDrawbridgeMonth < 2) return ActionResult.fail(s, "Drawbridge cooldown 2 months.");
        s.lastDrawbridgeMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌉 Drawbridge: traffic and tall mast both through ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌉 Drawbridge: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🌉 Drawbridge: gate jammed, miles backed up.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveKnotSchool(GameState s, int perfect) {
        if (s.month - s.lastKnotSchoolMonth < 2) return ActionResult.fail(s, "Knot school cooldown 2 months.");
        s.lastKnotSchoolMonth = s.month;
        long revenue = perfect * 60_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪢 Knot school: new sailors certified ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪢 Knot school: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪢 Knot school: practical exam mostly failed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSkylight(GameState s, int perfect) {
        if (s.month - s.lastSkylightMonth < 2) return ActionResult.fail(s, "Skylight crew cooldown 2 months.");
        s.lastSkylightMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪟 Skylight cleaning: atrium ablaze with sun ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪟 Skylight cleaning: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪟 Skylight cleaning: water streaks on the glass.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveRadioTelescope(GameState s, int perfect) {
        if (s.month - s.lastRadioTelescopeMonth < 2) return ActionResult.fail(s, "Radio telescope cooldown 2 months.");
        s.lastRadioTelescopeMonth = s.month;
        s.radioScansLogged += 1;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "📡 Radio telescope: pulsar timing nailed ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "📡 Radio telescope: " + perfect + "/4 right.");
        } else {
            addNews(s, "📡 Radio telescope: RFI swamped the night.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveStreetlight(GameState s, int perfect) {
        if (s.month - s.lastStreetlightMonth < 2) return ActionResult.fail(s, "Streetlight crew cooldown 2 months.");
        s.lastStreetlightMonth = s.month;
        long revenue = perfect * 65_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "💡 Streetlight crew: dark blocks lit again ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "💡 Streetlight crew: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "💡 Streetlight crew: outage complaints doubled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGlassblower(GameState s, int perfect) {
        if (s.month - s.lastGlassblowerMonth < 2) return ActionResult.fail(s, "Glassblower cooldown 2 months.");
        s.lastGlassblowerMonth = s.month;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🌬 Glassblower: museum bought the vase ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🌬 Glassblower: " + perfect + "/4 right.");
        } else {
            addNews(s, "🌬 Glassblower: gather cracked at the lehr.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveGarbageRoute(GameState s, int perfect) {
        if (s.month - s.lastGarbageRouteMonth < 2) return ActionResult.fail(s, "Garbage route cooldown 2 months.");
        s.lastGarbageRouteMonth = s.month;
        s.binsCollected += 80;
        long revenue = perfect * 60_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛻 Garbage route: streets spotless by 8 a.m. ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛻 Garbage route: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 2, 0, 100);
            addNews(s, "🛻 Garbage route: bins overflowing all weekend.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveBikeRace(GameState s, int perfect) {
        if (s.month - s.lastBikeRaceMonth < 2) return ActionResult.fail(s, "Bike race cooldown 2 months.");
        s.lastBikeRaceMonth = s.month;
        long revenue = perfect * 75_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚴 Bike race: peloton clean through the finish ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚴 Bike race: " + perfect + "/4 right.");
        } else {
            addNews(s, "🚴 Bike race: pile-up at the cobbles.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAirShow(GameState s, int perfect) {
        if (s.month - s.lastAirShowMonth < 2) return ActionResult.fail(s, "Air show cooldown 2 months.");
        s.lastAirShowMonth = s.month;
        s.airShowFlights += 1;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛬 Air show: aerobatic team thrilled the crowd ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛬 Air show: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🛬 Air show: low pass overshot the flight line.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMriClinic(GameState s, int perfect) {
        if (s.month - s.lastMriClinicMonth < 2) return ActionResult.fail(s, "MRI clinic cooldown 2 months.");
        s.lastMriClinicMonth = s.month;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🧲 MRI clinic: same-day reads, queues vanished ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🧲 MRI clinic: " + perfect + "/4 right.");
        } else {
            addNews(s, "🧲 MRI clinic: scan blurred, rebook required.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveFerryTerminal(GameState s, int perfect) {
        if (s.month - s.lastFerryTerminalMonth < 2) return ActionResult.fail(s, "Ferry terminal cooldown 2 months.");
        s.lastFerryTerminalMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "⛴ Ferry terminal: full sailings, no delays ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "⛴ Ferry terminal: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "⛴ Ferry terminal: car-deck spilled fuel, sailing cancelled.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAntique(GameState s, int perfect) {
        if (s.month - s.lastAntiqueMonth < 2) return ActionResult.fail(s, "Antique studio cooldown 2 months.");
        s.lastAntiqueMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪞 Antique restorer: dealer paid top dollar ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪞 Antique restorer: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪞 Antique restorer: aggressive solvent ruined the patina.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveQuilting(GameState s, int perfect) {
        if (s.month - s.lastQuiltingMonth < 2) return ActionResult.fail(s, "Quilting bee cooldown 2 months.");
        s.lastQuiltingMonth = s.month;
        s.quiltsFinished += 2;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪡 Quilting bee: heirloom quilts auctioned for charity ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪡 Quilting bee: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪡 Quilting bee: blocks misaligned, rework needed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveAvalanche(GameState s, int perfect) {
        if (s.month - s.lastAvalancheMonth < 2) return ActionResult.fail(s, "Avalanche patrol cooldown 2 months.");
        s.lastAvalancheMonth = s.month;
        long revenue = perfect * 70_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🏔 Avalanche patrol: bowl stable, lifts open ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🏔 Avalanche patrol: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 2, 0, 100);
            addNews(s, "🏔 Avalanche patrol: slab released over the run, area closed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveSolarArray(GameState s, int perfect) {
        if (s.month - s.lastSolarArrayMonth < 2) return ActionResult.fail(s, "Solar array cooldown 2 months.");
        s.lastSolarArrayMonth = s.month;
        long revenue = perfect * 85_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪐 Solar array: output back to nameplate ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪐 Solar array: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪐 Solar array: string offline, generation down 8%.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveTollPlaza(GameState s, int perfect) {
        if (s.month - s.lastTollPlazaMonth < 2) return ActionResult.fail(s, "Toll plaza cooldown 2 months.");
        s.lastTollPlazaMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🚦 Toll plaza: no queue, all lanes flowing ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🚦 Toll plaza: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🚦 Toll plaza: tailback past the merge.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveMosaic(GameState s, int perfect) {
        if (s.month - s.lastMosaicMonth < 2) return ActionResult.fail(s, "Mosaic studio cooldown 2 months.");
        s.lastMosaicMonth = s.month;
        long revenue = perfect * 80_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪨 Mosaic artist: civic floor blessed by the bishop ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪨 Mosaic artist: " + perfect + "/4 right.");
        } else {
            addNews(s, "🪨 Mosaic artist: tesserae shifted before set.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveCurtainWall(GameState s, int perfect) {
        if (s.month - s.lastCurtainWallMonth < 2) return ActionResult.fail(s, "Curtain wall cooldown 2 months.");
        s.lastCurtainWallMonth = s.month;
        long revenue = perfect * 95_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 1, 0, 100);
            addNews(s, "🪟 Curtain wall: floor topped out on time ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🪟 Curtain wall: " + perfect + "/4 right.");
        } else {
            s.player().approval = clamp(s.player().approval - 1, 0, 100);
            addNews(s, "🪟 Curtain wall: panel fell on the sidewalk shed.");
        }
        return ActionResult.ok(s);
    }

    public static ActionResult resolveDroneShow(GameState s, int perfect) {
        if (s.month - s.lastDroneShowMonth < 2) return ActionResult.fail(s, "Drone show cooldown 2 months.");
        s.lastDroneShowMonth = s.month;
        s.droneFormationsRun += 1;
        long revenue = perfect * 90_000L;
        s.player().treasury += revenue;
        if (perfect >= 4) {
            s.player().approval = clamp(s.player().approval + 2, 0, 100);
            addNews(s, "🛸 Drone show: sky portrait dazzled the crowd ($" + (revenue / 1000) + "K).");
        } else if (perfect >= 2) {
            addNews(s, "🛸 Drone show: " + perfect + "/4 right.");
        } else {
            addNews(s, "🛸 Drone show: GPS drift, half the swarm froze.");
        }
        return ActionResult.ok(s);
    }

    private static void issueReportCard(GameState s) {
        int score = s.liveProjectedLegacy;
        String grade;
        if (score >= 250) grade = "A";
        else if (score >= 180) grade = "B";
        else if (score >= 110) grade = "C";
        else if (score >= 50) grade = "D";
        else grade = "F";
        s.lastReportCardGrade = grade;
        if (grade.equals("A")) { s.player().approval = clamp(s.player().approval + 4, 0, 100); }
        else if (grade.equals("F")) { s.player().approval = Math.max(0, s.player().approval - 4); }
        addNews(s, "TERM REPORT CARD: Grade " + grade + " (legacy index " + score + ").");
    }
}
