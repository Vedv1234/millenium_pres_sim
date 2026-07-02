package com.millenium.presidentsim.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.millenium.presidentsim.data.remote.CloudSaveSummary;
import com.millenium.presidentsim.data.remote.FirebaseRepository;
import com.millenium.presidentsim.data.repo.CountryRepository;
import com.millenium.presidentsim.data.repo.SaveRepository;
import com.millenium.presidentsim.domain.engine.ActionResult;
import com.millenium.presidentsim.domain.engine.EspionageOp;
import com.millenium.presidentsim.domain.engine.GameEngine;
import com.millenium.presidentsim.domain.model.AdvisorType;
import com.millenium.presidentsim.domain.model.BuildingType;
import com.millenium.presidentsim.domain.model.Country;
import com.millenium.presidentsim.domain.model.Difficulty;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.domain.model.Ideology;
import com.millenium.presidentsim.domain.model.Amendment;
import com.millenium.presidentsim.domain.model.AnthemTheme;
import com.millenium.presidentsim.domain.model.Commodity;
import com.millenium.presidentsim.domain.model.CyberOp;
import com.millenium.presidentsim.domain.model.HolidayType;
import com.millenium.presidentsim.domain.model.LegacyProject;
import com.millenium.presidentsim.domain.model.SpaceMilestone;
import com.millenium.presidentsim.domain.model.TariffLevel;
import com.millenium.presidentsim.domain.model.SummitTopic;
import com.millenium.presidentsim.domain.model.TechNode;
import com.millenium.presidentsim.domain.model.TreatyType;
import com.millenium.presidentsim.domain.model.WorldEventType;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/**
 * Shared ViewModel — scoped to the host Activity, so every Fragment observes the same state.
 *
 * State exposed as LiveData<GameState>. Engine actions are run synchronously on the main
 * thread (they are pure CPU work over a single in-memory state object) then re-posted; saves
 * to Room go to a background executor.
 */
@HiltViewModel
public class GameViewModel extends ViewModel {

    private final SaveRepository saveRepo;
    private final CountryRepository countryRepo;
    private final FirebaseRepository firebaseRepo;

    private final MutableLiveData<GameState> stateLive = new MutableLiveData<>();
    private final MutableLiveData<String> toastLive = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadingLive = new MutableLiveData<>(false);

    private final ExecutorService bg = Executors.newSingleThreadExecutor();

    @Inject
    public GameViewModel(SaveRepository saveRepo,
                         CountryRepository countryRepo,
                         FirebaseRepository firebaseRepo) {
        this.saveRepo = saveRepo;
        this.countryRepo = countryRepo;
        this.firebaseRepo = firebaseRepo;
        bg.execute(() -> {
            GameState s = saveRepo.loadLatestBlocking();
            if (s != null) stateLive.postValue(s);
        });
    }

    public LiveData<GameState> state() { return stateLive; }
    public LiveData<String> toast() { return toastLive; }
    public LiveData<Boolean> loading() { return loadingLive; }

    public List<Country> countries() { return countryRepo.countries(); }
    public List<TechNode> techs() { return countryRepo.techs(); }

    public void clearToast() { toastLive.setValue(null); }

    public void newGame(String countryId) {
        newGame(countryId, Difficulty.NORMAL);
    }

    public void newGame(String countryId, Difficulty diff) {
        newGame(countryId, diff, Ideology.DEMOCRACY);
    }

    public void newGame(String countryId, Difficulty diff, Ideology ideo) {
        GameState s = GameEngine.newGame(countryId, countryRepo.countries(), diff, ideo);
        stateLive.setValue(s);
        saveRepo.save(s);
    }

    public void nextTurn() {
        GameState s = stateLive.getValue();
        if (s == null) return;
        GameEngine.advanceTurn(s);
        stateLive.setValue(s);
        saveRepo.save(s);
    }

    public void build(BuildingType type) { apply(s -> GameEngine.startBuild(s, s.playerCountryId, type)); }
    public void research(TechNode t)     { apply(s -> GameEngine.startResearch(s, s.playerCountryId, t)); }
    public void propose(TreatyType t, String withId) { apply(s -> GameEngine.proposeTreaty(s, withId, t)); }
    public void declareWar(String id)    { apply(s -> GameEngine.declareWar(s, id)); }
    public void peace(String id)         { apply(s -> GameEngine.suePeace(s, id)); }
    public void summit(SummitTopic topic){ apply(s -> GameEngine.hostSummit(s, topic)); }
    public void voteSummit(String id, boolean yes) { apply(s -> GameEngine.voteOnSummit(s, id, yes)); }
    public void toggleSanction(String id) { apply(s -> GameEngine.toggleSanction(s, id)); }
    public void takeLoan() { apply(GameEngine::takeLoan); }
    public void espionage(String id, EspionageOp op) { apply(s -> GameEngine.runEspionage(s, id, op)); }
    public void hireAdvisor(AdvisorType t) { apply(s -> GameEngine.hireAdvisor(s, t)); }
    public void fireAdvisor(AdvisorType t) { apply(s -> GameEngine.fireAdvisor(s, t)); }
    public void propaganda() { apply(GameEngine::propaganda); }
    public void sellResources() { apply(GameEngine::sellResources); }
    public void nuclearStrike(String id) { apply(s -> GameEngine.nuclearStrike(s, id)); }
    public void hostWorldEvent(WorldEventType t) { apply(s -> GameEngine.hostWorldEvent(s, t)); }
    public void toggleStateMedia() { apply(GameEngine::toggleStateMedia); }
    public void setInterestRate(int level) { apply(s -> GameEngine.setInterestRate(s, level)); }
    public void antiCorruption() { apply(GameEngine::antiCorruptionDrive); }
    public void toggleConscription() { apply(GameEngine::toggleConscription); }
    public void launchSpace(SpaceMilestone m) { apply(s -> GameEngine.launchSpaceMission(s, m)); }
    public void suppressRebellion() { apply(GameEngine::suppressRebellion); }
    public void multiEmbargo(String id) { apply(s -> GameEngine.declareMultiEmbargo(s, id)); }
    public void liftMultiEmbargo(String id) { apply(s -> GameEngine.liftMultiEmbargo(s, id)); }
    public void raidBlackMarket() { apply(GameEngine::raidBlackMarket); }
    public void passAmendment(Amendment a) { apply(s -> GameEngine.passAmendment(s, a)); }
    public void buyMediaOutlet() { apply(GameEngine::buyMediaOutlet); }
    public void sendForeignAid(String id) { apply(s -> GameEngine.sendForeignAid(s, id)); }
    public void covertRegimeChange(String id) { apply(s -> GameEngine.covertRegimeChange(s, id)); }
    public void declareHoliday(HolidayType t) { apply(s -> GameEngine.declareHoliday(s, t)); }
    public void restructureDebt() { apply(GameEngine::restructureDebt); }
    public void diplomaticVisit(String id) { apply(s -> GameEngine.diplomaticVisit(s, id)); }
    public void sellCommodity(Commodity c, int units) { apply(s -> GameEngine.sellCommodity(s, c, units)); }
    public void buyCommodity(Commodity c, int units) { apply(s -> GameEngine.buyCommodity(s, c, units)); }
    public void cyberAttack(String id, CyberOp op) { apply(s -> GameEngine.cyberAttack(s, id, op)); }
    public void buildRefugeeCamp(String sourceId) { apply(s -> GameEngine.buildRefugeeCamp(s, sourceId)); }
    public void armsDeal(String id) { apply(s -> GameEngine.armsDeal(s, id)); }
    public void composeAnthem(AnthemTheme t) { apply(s -> GameEngine.composeAnthem(s, t)); }
    public void placateParty(String name) { apply(s -> GameEngine.placateParty(s, name)); }
    public void formTradeBloc(String name) { apply(s -> GameEngine.formTradeBloc(s, name)); }
    public void leaveTradeBloc() { apply(GameEngine::leaveTradeBloc); }
    public void repairBuilding(int idx) { apply(s -> GameEngine.repairBuilding(s, idx)); }
    public void startLegacyProject(LegacyProject p) { apply(s -> GameEngine.startLegacyProject(s, p)); }
    public void toggleDiplomaticImmunity() { apply(GameEngine::toggleDiplomaticImmunity); }
    public void startProxyWar(String id) { apply(s -> GameEngine.startProxyWar(s, id)); }
    public void endProxyWar(String id) { apply(s -> GameEngine.endProxyWar(s, id)); }
    public void depositFund(long amt) { apply(s -> GameEngine.depositToFund(s, amt)); }
    public void withdrawFund(long amt) { apply(s -> GameEngine.withdrawFromFund(s, amt)); }
    public void buildRadio() { apply(GameEngine::buildPropagandaRadio); }
    public void cabinetReshuffle() { apply(GameEngine::cabinetReshuffle); }
    public void declareEmergency() { apply(GameEngine::declareEmergency); }
    public void endEmergency() { apply(GameEngine::endEmergency); }
    public void setTariff(TariffLevel l) { apply(s -> GameEngine.setTariffLevel(s, l)); }
    public void toggleSurveillance() { apply(GameEngine::toggleSurveillance); }
    public void openEmbassy(String id) { apply(s -> GameEngine.openEmbassy(s, id)); }
    public void closeEmbassy(String id) { apply(s -> GameEngine.closeEmbassy(s, id)); }
    public void hostParade() { apply(GameEngine::hostParade); }
    public void demandReparations(String id) { apply(s -> GameEngine.demandReparations(s, id)); }
    public void leakScandal(String id) { apply(s -> GameEngine.leakScandal(s, id)); }
    public void dropLeaflets(String id) { apply(s -> GameEngine.dropLeaflets(s, id)); }
    public void printMoney() { apply(GameEngine::printMoney); }
    public void fileWarCrimes(String id) { apply(s -> GameEngine.fileWarCrimes(s, id)); }
    public void proposeMarriage(String id) { apply(s -> GameEngine.proposeMarriage(s, id)); }
    public void dissolveMarriage() { apply(GameEngine::dissolveMarriage); }
    public void fundThinkTank() { apply(GameEngine::fundThinkTank); }
    public void resettleRefugees() { apply(GameEngine::resettleRefugees); }
    public void deployAntiPiracy() { apply(GameEngine::deployAntiPiracy); }
    public void buildMuseum() { apply(GameEngine::buildMuseum); }
    public void setBlackOps(int level) { apply(s -> GameEngine.setBlackOpsBudget(s, level)); }
    public void startBrainGain() { apply(GameEngine::startBrainGain); }
    public void triggerEarlyCensus() { apply(GameEngine::triggerEarlyCensus); }
    public void upgradeFIA() { apply(GameEngine::upgradeFIA); }
    public void raiseDebtCeiling() { apply(GameEngine::raiseDebtCeiling); }
    public void toggleAusterity() { apply(GameEngine::toggleAusterity); }
    public void joinClimateAccord() { apply(GameEngine::joinClimateAccord); }
    public void leaveClimateAccord() { apply(GameEngine::leaveClimateAccord); }
    public void hostStateFuneral() { apply(GameEngine::hostStateFuneral); }
    public void skipStateFuneral() { apply(GameEngine::skipStateFuneral); }
    public void toggleUndergroundCrackdown() { apply(GameEngine::toggleUndergroundCrackdown); }
    public void toggleLottery() { apply(GameEngine::toggleLottery); }
    public void backChannelPeace(String enemyId) { apply(s -> GameEngine.backChannelPeace(s, enemyId)); }
    public void launchTourismCampaign() { apply(GameEngine::launchTourismCampaign); }
    public void buildDesalinationPlant() { apply(GameEngine::buildDesalinationPlant); }
    public void toggleNationalGuard() { apply(GameEngine::toggleNationalGuard); }
    public void toggleMediaCensorship() { apply(GameEngine::toggleMediaCensorship); }
    public void establishNationalAirline() { apply(GameEngine::establishNationalAirline); }
    public void privatizeAirline() { apply(GameEngine::privatizeAirline); }
    public void signArmsLimitation() { apply(GameEngine::signArmsLimitation); }
    public void breakArmsLimitation() { apply(GameEngine::breakArmsLimitation); }
    public void setPopulationPolicy(com.millenium.presidentsim.domain.model.PopulationPolicy p) { apply(s -> GameEngine.setPopulationPolicy(s, p)); }
    public void upgradeCyberDefense() { apply(GameEngine::upgradeCyberDefense); }
    public void designateHeritageSite() { apply(GameEngine::designateHeritageSite); }
    public void grantAsylum(String sourceId) { apply(s -> GameEngine.grantAsylum(s, sourceId)); }
    public void upgradeTransit() { apply(GameEngine::upgradeTransit); }
    public void setStateReligion(com.millenium.presidentsim.domain.model.StateReligion r) { apply(s -> GameEngine.setStateReligion(s, r)); }
    public void toggleForeignStudents() { apply(GameEngine::toggleForeignStudents); }
    public void buildBorderWall() { apply(GameEngine::buildBorderWall); }
    public void demolishBorderWall() { apply(GameEngine::demolishBorderWall); }
    public void toggleSportsLeague() { apply(GameEngine::toggleSportsLeague); }
    public void hostInternationalChampionship() { apply(GameEngine::hostInternationalChampionship); }
    public void upgradePandemicPrep() { apply(GameEngine::upgradePandemicPrep); }
    public void buildArchives() { apply(GameEngine::buildArchives); }
    public void formIntelAlliance() { apply(GameEngine::formIntelAlliance); }
    public void disbandIntelAlliance() { apply(GameEngine::disbandIntelAlliance); }
    public void pegCurrency(String targetId) { apply(s -> GameEngine.pegCurrency(s, targetId)); }
    public void breakCurrencyPeg() { apply(GameEngine::breakCurrencyPeg); }
    public void upgradeDisasterRelief() { apply(GameEngine::upgradeDisasterRelief); }
    public void sendEnvoy(String targetId) { apply(s -> GameEngine.sendEnvoy(s, targetId)); }
    public void recallEnvoy(String targetId) { apply(s -> GameEngine.recallEnvoy(s, targetId)); }
    public void chooseNationalBrand(com.millenium.presidentsim.domain.model.NationalBrand b) { apply(s -> GameEngine.chooseNationalBrand(s, b)); }
    public void toggleWhistleblower() { apply(GameEngine::toggleWhistleblower); }
    public void inviteForeignBase() { apply(GameEngine::inviteForeignBase); }
    public void evictForeignBase() { apply(GameEngine::evictForeignBase); }
    public void togglePensionFund() { apply(GameEngine::togglePensionFund); }
    public void toggleSpaceTourism() { apply(GameEngine::toggleSpaceTourism); }
    public void toggleDigitalCurrency() { apply(GameEngine::toggleDigitalCurrency); }
    public void toggleFreeTradeZone() { apply(GameEngine::toggleFreeTradeZone); }
    public void setNationalService(com.millenium.presidentsim.domain.model.NationalServiceType t) { apply(s -> GameEngine.setNationalService(s, t)); }
    public void toggleOffshoreBanking() { apply(GameEngine::toggleOffshoreBanking); }
    public void toggleEnergyExport() { apply(GameEngine::toggleEnergyExport); }
    public void toggleHealthInsurance() { apply(GameEngine::toggleHealthInsurance); }
    public void buildFilmStudio() { apply(GameEngine::buildFilmStudio); }
    public void establishFederalReserve() { apply(GameEngine::establishFederalReserve); }
    public void toggleAgriSubsidy() { apply(GameEngine::toggleAgriSubsidy); }
    public void toggleCyberEspionageRing() { apply(GameEngine::toggleCyberEspionageRing); }
    public void buildMonument() { apply(GameEngine::buildMonument); }
    public void integrateRefugees() { apply(GameEngine::integrateRefugees); }
    public void formSanctionCoalition(String targetId) { apply(s -> GameEngine.formSanctionCoalition(s, targetId)); }
    public void liftSanctionCoalition(String targetId) { apply(s -> GameEngine.liftSanctionCoalition(s, targetId)); }
    public void issueWarBonds() { apply(GameEngine::issueWarBonds); }
    public void activateClimateEngineering() { apply(GameEngine::activateClimateEngineering); }
    public void upgradePublicHousing() { apply(GameEngine::upgradePublicHousing); }
    public void hireMercenaries() { apply(GameEngine::hireMercenaries); }
    public void sendDiplomaticGift(String targetId) { apply(s -> GameEngine.sendDiplomaticGift(s, targetId)); }
    public void buildBunker() { apply(GameEngine::buildBunker); }
    public void toggleVeteransFunding() { apply(GameEngine::toggleVeteransFunding); }
    public void covertAssassination(String targetId) { apply(s -> GameEngine.covertAssassination(s, targetId)); }
    public void buildReserveCorps() { apply(GameEngine::buildReserveCorps); }
    public void debtNatureSwap() { apply(GameEngine::debtNatureSwap); }
    public void toggleTechExportBan(String targetId) { apply(s -> GameEngine.toggleTechExportBan(s, targetId)); }
    public void appointSuccessor(com.millenium.presidentsim.domain.model.SuccessorType t) { apply(s -> GameEngine.appointSuccessor(s, t)); }
    public void fileCourtCase(String targetId) { apply(s -> GameEngine.fileCourtCase(s, targetId)); }
    public void buyStockpile(String commodity) { apply(s -> GameEngine.buyStockpile(s, commodity)); }
    public void sellStockpile(String commodity) { apply(s -> GameEngine.sellStockpile(s, commodity)); }
    public void toggleMaintenanceFund() { apply(GameEngine::toggleMaintenanceFund); }
    public void toggleDiplomaticBoycott(String targetId) { apply(s -> GameEngine.toggleDiplomaticBoycott(s, targetId)); }
    public void toggleCyberInsurance() { apply(GameEngine::toggleCyberInsurance); }
    public void investCampaignFund(long amount) { apply(s -> GameEngine.investCampaignFund(s, amount)); }
    public void toggleNationalFirewall() { apply(GameEngine::toggleNationalFirewall); }
    public void sabotageTradeRoutes(String targetId) { apply(s -> GameEngine.sabotageTradeRoutes(s, targetId)); }
    public void toggleGoldStandard() { apply(GameEngine::toggleGoldStandard); }
    public void toggleAidAgency() { apply(GameEngine::toggleAidAgency); }
    public void emergencyStimulus() { apply(GameEngine::emergencyStimulus); }
    public void declareMartialLaw() { apply(GameEngine::declareMartialLaw); }
    public void endMartialLaw() { apply(GameEngine::endMartialLaw); }
    public void launchAsteroidMining() { apply(GameEngine::launchAsteroidMining); }
    public void culturalExchange(String targetId) { apply(s -> GameEngine.culturalExchange(s, targetId)); }
    public void buildNationalId() { apply(GameEngine::buildNationalId); }
    public void toggleFdi() { apply(GameEngine::toggleFdi); }
    public void buildPresidentialLibrary() { apply(GameEngine::buildPresidentialLibrary); }
    public void callConvention() { apply(GameEngine::callConvention); }
    public void chooseReform(com.millenium.presidentsim.domain.model.ConstitutionalReform r) { apply(s -> GameEngine.chooseReform(s, r)); }
    public void toggleArmsFactory() { apply(GameEngine::toggleArmsFactory); }
    public void buildDoomsdayVault() { apply(GameEngine::buildDoomsdayVault); }
    public void toggleCryptoMining() { apply(GameEngine::toggleCryptoMining); }
    public void activateCrisisHotline() { apply(GameEngine::activateCrisisHotline); }
    public void toggleRetirementFund() { apply(GameEngine::toggleRetirementFund); }
    public void proposeWorldGovernment() { apply(GameEngine::proposeWorldGovernment); }
    public void upgradeToEconomicUnion() { apply(GameEngine::upgradeToEconomicUnion); }
    public void writeMemoir() { apply(GameEngine::writeMemoir); }
    public void buildEmergencyBroadcast() { apply(GameEngine::buildEmergencyBroadcast); }
    public void hostMegaSummit() { apply(GameEngine::hostMegaSummit); }
    public void launchSpaceColony() { apply(GameEngine::launchSpaceColony); }
    public void proposeNuclearDisarmament() { apply(GameEngine::proposeNuclearDisarmament); }
    public void toggleGlobalHealth() { apply(GameEngine::toggleGlobalHealth); }
    public void buryTimeCapsule() { apply(GameEngine::buryTimeCapsule); }
    public void grantAmnesty() { apply(GameEngine::grantAmnesty); }
    public void launchTerraform() { apply(GameEngine::launchTerraform); }
    public void fillDisasterFund() { apply(GameEngine::fillDisasterFund); }
    public void attemptCulturalRevolution() { apply(GameEngine::attemptCulturalRevolution); }
    public void holdReferendum() { apply(GameEngine::holdReferendum); }
    public void doomsdayOverride() { apply(GameEngine::doomsdayOverride); }
    public void declareTradeWar(String targetId) { apply(s -> GameEngine.declareTradeWar(s, targetId)); }
    public void endTradeWar(String targetId) { apply(s -> GameEngine.endTradeWar(s, targetId)); }
    public void holdFestival() { apply(GameEngine::holdFestival); }
    public void toggleCitizenProtection() { apply(GameEngine::toggleCitizenProtection); }
    public void emergencyCabinetMeeting(int choice) { apply(s -> GameEngine.emergencyCabinetMeeting(s, choice)); }
    public void launchPropagandaBlitz() { apply(GameEngine::launchPropagandaBlitz); }
    public void giveLegacySpeech() { apply(GameEngine::giveLegacySpeech); }
    public void surrenderWar(String opponentId) { apply(s -> GameEngine.surrenderWar(s, opponentId)); }
    public void launchEconEspionage(String targetId) { apply(s -> GameEngine.launchEconEspionage(s, targetId)); }
    public void recallAmbassador(String targetId) { apply(s -> GameEngine.recallAmbassador(s, targetId)); }
    public void restoreAmbassador(String targetId) { apply(s -> GameEngine.restoreAmbassador(s, targetId)); }
    public void superLotteryDraw() { apply(GameEngine::superLotteryDraw); }
    public void debtJubilee() { apply(GameEngine::debtJubilee); }
    public void formSecretTreaty(String allyId) { apply(s -> GameEngine.formSecretTreaty(s, allyId)); }
    public void buildAiLab() { apply(GameEngine::buildAiLab); }
    public void renegotiatePeace(String opponentId) { apply(s -> GameEngine.renegotiatePeace(s, opponentId)); }
    public void propagandaCounter() { apply(GameEngine::propagandaCounter); }
    public void formExileGovernment() { apply(GameEngine::formExileGovernment); }
    public void toggleCoalition() { apply(GameEngine::toggleCoalition); }
    public void fundStrategicReserve() { apply(GameEngine::fundStrategicReserve); }
    public void navalBlockade(String targetId) { apply(s -> GameEngine.navalBlockade(s, targetId)); }
    public void toggleSciencePrize() { apply(GameEngine::toggleSciencePrize); }
    public void sellDiasporaBonds() { apply(GameEngine::sellDiasporaBonds); }
    public void declareMourning() { apply(GameEngine::declareMourning); }
    public void setBudgetPlan(int mil, int econ, int welfare) { apply(s -> GameEngine.setBudgetPlan(s, mil, econ, welfare)); }
    public void pressConferenceAnswer(int appr, int relAll, long treasury) { apply(s -> GameEngine.pressConferenceAnswer(s, appr, relAll, treasury)); }
    public void stateOfUnion(int appr, int culture, int edu, int mil) { apply(s -> GameEngine.stateOfUnion(s, appr, culture, edu, mil)); }
    public void sendForeignAidAmount(String targetId, long amount) { apply(s -> GameEngine.sendForeignAidAmount(s, targetId, amount)); }
    public void commitBattle(String opp, int army, int navy, int air) { apply(s -> GameEngine.commitBattle(s, opp, army, navy, air)); }
    public void buyStock(int shares) { apply(s -> GameEngine.buyStock(s, shares)); }
    public void sellStock() { apply(GameEngine::sellStock); }
    public void negotiateTreaty(String withId, TreatyType type, int sweetenerM) { apply(s -> GameEngine.negotiateTreaty(s, withId, type, sweetenerM)); }
    public void debatePerformance(int points) { apply(s -> GameEngine.debatePerformance(s, points)); }
    public void hostageRescue(int pressure) { apply(s -> GameEngine.hostageRescue(s, pressure)); }
    public void diplomaticPoker(String targetId, long bet, boolean bluff) { apply(s -> GameEngine.diplomaticPoker(s, targetId, bet, bluff)); }
    public void coupNightDefense(int actionsCorrect) { apply(s -> GameEngine.coupNightDefense(s, actionsCorrect)); }
    public void quizShow(int correct) { apply(s -> GameEngine.quizShow(s, correct)); }
    public void designerParade(boolean mil, boolean cul, boolean fw) { apply(s -> GameEngine.designerParade(s, mil, cul, fw)); }
    public void takeOath(int theme) { apply(s -> GameEngine.takeOath(s, theme)); }
    public void investigateScandal(boolean correct) { apply(s -> GameEngine.investigateScandal(s, correct)); }
    public void missileDefense(int intercepts) { apply(s -> GameEngine.missileDefense(s, intercepts)); }
    public void spendPoliticalCapital(int points) { apply(s -> GameEngine.spendPoliticalCapital(s, points)); }
    public void summitSeating(int score) { apply(s -> GameEngine.summitSeating(s, score)); }
    public void interrogation(boolean correct) { apply(s -> GameEngine.interrogation(s, correct)); }
    public void defuseBomb(boolean success) { apply(s -> GameEngine.defuseBomb(s, success)); }
    public void resourceAuction(long bid, long rivalBid) { apply(s -> GameEngine.resourceAuction(s, bid, rivalBid)); }
    public void borderControl(int correctCalls) { apply(s -> GameEngine.borderControl(s, correctCalls)); }
    public void nationalIPO(int price, int idealPrice) { apply(s -> GameEngine.nationalIPO(s, price, idealPrice)); }
    public void codeBreaker(boolean cracked) { apply(s -> GameEngine.codeBreaker(s, cracked)); }
    public void voteWhip(int votesWon) { apply(s -> GameEngine.voteWhip(s, votesWon)); }
    public void placeForecastBet(boolean up, long stake) { apply(s -> GameEngine.placeForecastBet(s, up, stake)); }
    public void stateBanquet(String targetId, boolean matched) { apply(s -> GameEngine.stateBanquet(s, targetId, matched)); }
    public void disasterTriage(int saved) { apply(s -> GameEngine.disasterTriage(s, saved)); }
    public void buildGadget(boolean correct) { apply(s -> GameEngine.buildGadget(s, correct)); }
    public void setTaxRate(int rate) { apply(s -> GameEngine.setTaxRate(s, rate)); }
    public void whackCorruption(int caught) { apply(s -> GameEngine.whackCorruption(s, caught)); }
    public void diplomaticStandoff(String targetId, boolean won) { apply(s -> GameEngine.diplomaticStandoff(s, targetId, won)); }
    public void scratchCard(int matched) { apply(s -> GameEngine.scratchCard(s, matched)); }
    public void speechwriter(int appr, int cul) { apply(s -> GameEngine.speechwriter(s, appr, cul)); }
    public void prisonerSwap(String targetId, int count) { apply(s -> GameEngine.prisonerSwap(s, targetId, count)); }
    public void ethicalDilemma(int choice) { apply(s -> GameEngine.ethicalDilemma(s, choice)); }
    public void intelMemory(boolean correct) { apply(s -> GameEngine.intelMemory(s, correct)); }
    public void pressSpin(boolean good) { apply(s -> GameEngine.pressSpin(s, good)); }
    public void tugOfWar(boolean won) { apply(s -> GameEngine.tugOfWar(s, won)); }
    public void luckySlots(int matched) { apply(s -> GameEngine.luckySlots(s, matched)); }
    public void pipelineRouter(boolean efficient) { apply(s -> GameEngine.pipelineRouter(s, efficient)); }
    public void spyHunt(boolean found) { apply(s -> GameEngine.spyHunt(s, found)); }
    public void budgetScales(boolean balanced) { apply(s -> GameEngine.budgetScales(s, balanced)); }
    public void pushLuckDice(long winnings) { apply(s -> GameEngine.pushLuckDice(s, winnings)); }
    public void sloganScramble(boolean correct) { apply(s -> GameEngine.sloganScramble(s, correct)); }
    public void triviaDuel(String rivalId, boolean won) { apply(s -> GameEngine.triviaDuel(s, rivalId, won)); }
    public void flagDesigner(int cul, int appr) { apply(s -> GameEngine.flagDesigner(s, cul, appr)); }
    public void memoryMatch(int flips) { apply(s -> GameEngine.memoryMatch(s, flips)); }
    public void lockPicking(boolean opened) { apply(s -> GameEngine.lockPicking(s, opened)); }
    public void hangmanDecode(boolean solved) { apply(s -> GameEngine.hangmanDecode(s, solved)); }
    public void artilleryStrike(String targetId, boolean hit) { apply(s -> GameEngine.artilleryStrike(s, targetId, hit)); }
    public void constellationConnect(boolean correct) { apply(s -> GameEngine.constellationConnect(s, correct)); }
    public void highLowCard(int streak) { apply(s -> GameEngine.highLowCard(s, streak)); }
    public void electionMap(int regionsWon) { apply(s -> GameEngine.electionMap(s, regionsWon)); }
    public void heistPlanner(String targetId, boolean success) { apply(s -> GameEngine.heistPlanner(s, targetId, success)); }
    public void submarineHunt(String targetId, boolean found) { apply(s -> GameEngine.submarineHunt(s, targetId, found)); }
    public void escapeRoom(boolean solved) { apply(s -> GameEngine.escapeRoom(s, solved)); }
    public void vaccineSequencer(boolean correct) { apply(s -> GameEngine.vaccineSequencer(s, correct)); }
    public void tightropeBalance(int score) { apply(s -> GameEngine.tightropeBalance(s, score)); }
    public void ticTacToeDuel(String rivalId, int result) { apply(s -> GameEngine.ticTacToeDuel(s, rivalId, result)); }
    public void powerGridRepair(boolean solved) { apply(s -> GameEngine.powerGridRepair(s, solved)); }
    public void caesarCipher(boolean decoded) { apply(s -> GameEngine.caesarCipher(s, decoded)); }
    public void spotOddOne(boolean correct) { apply(s -> GameEngine.spotOddOne(s, correct)); }
    public void skyscraperStacker(int height) { apply(s -> GameEngine.skyscraperStacker(s, height)); }
    public void fishingVotes(int caught) { apply(s -> GameEngine.fishingVotes(s, caught)); }
    public void towerHanoi(int moves) { apply(s -> GameEngine.towerHanoi(s, moves)); }
    public void mathDrill(boolean correct) { apply(s -> GameEngine.mathDrill(s, correct)); }
    public void plinko(long payout) { apply(s -> GameEngine.plinko(s, payout)); }
    public void darts(int score) { apply(s -> GameEngine.darts(s, score)); }
    public void rhythmDrum(boolean perfect) { apply(s -> GameEngine.rhythmDrum(s, perfect)); }
    public void tradeRoute(boolean optimal) { apply(s -> GameEngine.tradeRoute(s, optimal)); }
    public void connectFour(String rivalId, int result) { apply(s -> GameEngine.connectFour(s, rivalId, result)); }
    public void anagram(boolean solved) { apply(s -> GameEngine.anagram(s, solved)); }
    public void numberSequence(boolean correct) { apply(s -> GameEngine.numberSequence(s, correct)); }
    public void emojiRiddle(boolean correct) { apply(s -> GameEngine.emojiRiddle(s, correct)); }
    public void mazeRun(boolean reached) { apply(s -> GameEngine.mazeRun(s, reached)); }
    public void trueFalseBlitz(int correct) { apply(s -> GameEngine.trueFalseBlitz(s, correct)); }
    public void blackjack(boolean won, long bet) { apply(s -> GameEngine.blackjack(s, won, bet)); }
    public void mastermind(boolean cracked) { apply(s -> GameEngine.mastermind(s, cracked)); }
    public void wordSearch(boolean found) { apply(s -> GameEngine.wordSearch(s, found)); }
    public void sudokuMini(boolean solved) { apply(s -> GameEngine.sudokuMini(s, solved)); }
    public void crossword(boolean correct) { apply(s -> GameEngine.crossword(s, correct)); }
    public void prizeWheel(long payout) { apply(s -> GameEngine.prizeWheel(s, payout)); }
    public void cupShuffle(boolean correct) { apply(s -> GameEngine.cupShuffle(s, correct)); }
    public void counterfeitCoin(boolean found) { apply(s -> GameEngine.counterfeitCoin(s, found)); }
    public void riverCrossing(boolean solved) { apply(s -> GameEngine.riverCrossing(s, solved)); }
    public void kimsGame(boolean correct) { apply(s -> GameEngine.kimsGame(s, correct)); }
    public void twentyQuestions(boolean correct) { apply(s -> GameEngine.twentyQuestions(s, correct)); }
    public void pancakeSort(int flips) { apply(s -> GameEngine.pancakeSort(s, flips)); }
    public void yahtzee(int score) { apply(s -> GameEngine.yahtzee(s, score)); }
    public void snakesLadders(boolean won) { apply(s -> GameEngine.snakesLadders(s, won)); }
    public void schulteTable(boolean perfect) { apply(s -> GameEngine.schulteTable(s, perfect)); }
    public void wordChain(int length) { apply(s -> GameEngine.wordChain(s, length)); }
    public void make24(boolean correct) { apply(s -> GameEngine.make24(s, correct)); }
    public void bingo(boolean won) { apply(s -> GameEngine.bingo(s, won)); }
    public void minesweeper(boolean cleared) { apply(s -> GameEngine.minesweeper(s, cleared)); }
    public void slidingPuzzle(int moves) { apply(s -> GameEngine.slidingPuzzle(s, moves)); }
    public void liarsDice(boolean won, long bet) { apply(s -> GameEngine.liarsDice(s, won, bet)); }
    public void rouletteTable(boolean won, long bet, int mult) { apply(s -> GameEngine.rouletteTable(s, won, bet, mult)); }
    public void guessGdp(boolean close) { apply(s -> GameEngine.guessGdp(s, close)); }
    public void nameThatNation(boolean correct) { apply(s -> GameEngine.nameThatNation(s, correct)); }
    public void morseCode(boolean correct) { apply(s -> GameEngine.morseCode(s, correct)); }
    public void colorMixing(boolean correct) { apply(s -> GameEngine.colorMixing(s, correct)); }
    public void nonogram(boolean solved) { apply(s -> GameEngine.nonogram(s, solved)); }
    public void checkersJump(boolean cleared) { apply(s -> GameEngine.checkersJump(s, cleared)); }
    public void telephoneWhisper(boolean correct) { apply(s -> GameEngine.telephoneWhisper(s, correct)); }
    public void coinParlay(int streak) { apply(s -> GameEngine.coinParlay(s, streak)); }
    public void knapsack(boolean optimal) { apply(s -> GameEngine.knapsack(s, optimal)); }
    public void dominoes(boolean chained) { apply(s -> GameEngine.dominoes(s, chained)); }
    public void threatRank(boolean correct) { apply(s -> GameEngine.threatRank(s, correct)); }
    public void knightMove(boolean captured) { apply(s -> GameEngine.knightMove(s, captured)); }
    public void oddsEvens(boolean won, long bet) { apply(s -> GameEngine.oddsEvens(s, won, bet)); }
    public void categoriesQuiz(int correct, int total) { apply(s -> GameEngine.categoriesQuiz(s, correct, total)); }
    public void wordleGame(boolean solved, int guesses) { apply(s -> GameEngine.wordleGame(s, solved, guesses)); }
    public void matchCapitals(int correct, int total) { apply(s -> GameEngine.matchCapitals(s, correct, total)); }
    public void spotForgery(boolean correct) { apply(s -> GameEngine.spotForgery(s, correct)); }
    public void airTrafficControl(boolean safe) { apply(s -> GameEngine.airTrafficControl(s, safe)); }
    public void typoHunt(boolean correct) { apply(s -> GameEngine.typoHunt(s, correct)); }
    public void mergeTiles(int maxTile) { apply(s -> GameEngine.mergeTiles(s, maxTile)); }
    public void nim(boolean won) { apply(s -> GameEngine.nim(s, won)); }
    public void rpsls(String rivalId, int result) { apply(s -> GameEngine.rpsls(s, rivalId, result)); }
    public void armWrestle(boolean won) { apply(s -> GameEngine.armWrestle(s, won)); }
    public void magic8(int swing) { apply(s -> GameEngine.magic8(s, swing)); }
    public void nameYear(boolean correct) { apply(s -> GameEngine.nameYear(s, correct)); }
    public void reflexTap(boolean caught) { apply(s -> GameEngine.reflexTap(s, caught)); }
    public void reversi(boolean won) { apply(s -> GameEngine.reversi(s, won)); }
    public void battleship(boolean sunk) { apply(s -> GameEngine.battleship(s, sunk)); }
    public void pegSolitaire(boolean solved) { apply(s -> GameEngine.pegSolitaire(s, solved)); }
    public void dotsBoxes(boolean won) { apply(s -> GameEngine.dotsBoxes(s, won)); }
    public void sokoban(boolean solved) { apply(s -> GameEngine.sokoban(s, solved)); }
    public void mahjong(boolean cleared) { apply(s -> GameEngine.mahjong(s, cleared)); }
    public void penaltyShootout(boolean scored) { apply(s -> GameEngine.penaltyShootout(s, scored)); }
    public void logicGrid(boolean correct) { apply(s -> GameEngine.logicGrid(s, correct)); }
    public void clawMachine(boolean grabbed) { apply(s -> GameEngine.clawMachine(s, grabbed)); }
    public void hotAirBalloon(boolean onTarget) { apply(s -> GameEngine.hotAirBalloon(s, onTarget)); }
    public void spellingBee(boolean correct) { apply(s -> GameEngine.spellingBee(s, correct)); }
    public void archeryContest(int score) { apply(s -> GameEngine.archeryContest(s, score)); }
    public void froggerCross(boolean crossed) { apply(s -> GameEngine.froggerCross(s, crossed)); }
    public void towerDefense(boolean held) { apply(s -> GameEngine.towerDefense(s, held)); }
    public void fruitSlice(int combo) { apply(s -> GameEngine.fruitSlice(s, combo)); }
    public void jigsaw(boolean solved) { apply(s -> GameEngine.jigsaw(s, solved)); }
    public void plateSpinning(int kept) { apply(s -> GameEngine.plateSpinning(s, kept)); }
    public void bowling(int pins) { apply(s -> GameEngine.bowling(s, pins)); }
    public void upgradeTransport2() { apply(GameEngine::upgradeTransport2); }
    public void buildStrategicReserve() { apply(GameEngine::buildStrategicReserve); }
    public void setImmigrationPolicy(com.millenium.presidentsim.domain.model.ImmigrationPolicy p) { apply(s -> GameEngine.setImmigrationPolicy(s, p)); }
    public void sellCarbonCredits() { apply(GameEngine::sellCarbonCredits); }
    public void setPublicWages(int level) { apply(s -> GameEngine.setPublicWages(s, level)); }

    // Round 67
    public void investStockMarket(long amount) { apply(s -> GameEngine.investStockMarket(s, amount)); }
    public void sellStockHoldings() { apply(GameEngine::sellStockHoldings); }
    public void fundCyberDefense() { apply(GameEngine::fundCyberDefense); }
    public void respondOutbreak(int mode) { apply(s -> GameEngine.respondOutbreak(s, mode)); }
    public void hostSportsEvent(boolean won) { apply(s -> GameEngine.hostSportsEvent(s, won)); }
    public void playLottery(int guess, int draw) { apply(s -> GameEngine.playLottery(s, guess, draw)); }

    // Round 68
    public void establishWildlifeReserve() { apply(GameEngine::establishWildlifeReserve); }
    public void fundRehabPrograms(boolean on) { apply(s -> GameEngine.fundRehabPrograms(s, on)); }
    public void launchMentalHealthProgram(boolean on) { apply(s -> GameEngine.launchMentalHealthProgram(s, on)); }
    public void pushGenderEquality() { apply(GameEngine::pushGenderEquality); }
    public void hostEsportsTournament(int score) { apply(s -> GameEngine.hostEsportsTournament(s, score)); }
    public void hostCulinaryFestival(boolean great) { apply(s -> GameEngine.hostCulinaryFestival(s, great)); }

    // Round 69
    public void setTreatmentProgram(boolean on) { apply(s -> GameEngine.setTreatmentProgram(s, on)); }
    public void drugCrackdown() { apply(GameEngine::drugCrackdown); }
    public void fundIncubator() { apply(GameEngine::fundIncubator); }
    public void holdPitchCompetition(int quality) { apply(s -> GameEngine.holdPitchCompetition(s, quality)); }
    public void setAutomationLevel(int level) { apply(s -> GameEngine.setAutomationLevel(s, level)); }
    public void setRetraining(boolean on) { apply(s -> GameEngine.setRetraining(s, on)); }
    public void runDonorDrive() { apply(GameEngine::runDonorDrive); }
    public void expandBroadband() { apply(GameEngine::expandBroadband); }
    public void investRenewables() { apply(GameEngine::investRenewables); }

    // Round 70
    public void runPrCampaign() { apply(GameEngine::runPrCampaign); }
    public void buildUniversity() { apply(GameEngine::buildUniversity); }
    public void upgradePort() { apply(GameEngine::upgradePort); }
    public void swfDeposit(long amount) { apply(s -> GameEngine.swfDeposit(s, amount)); }
    public void swfWithdraw(long amount) { apply(s -> GameEngine.swfWithdraw(s, amount)); }
    public void investFilmIndustry() { apply(GameEngine::investFilmIndustry); }
    public void produceBlockbuster(boolean hit) { apply(s -> GameEngine.produceBlockbuster(s, hit)); }
    public void fundResearchSprint() { apply(GameEngine::fundResearchSprint); }

    // Round 71
    public void setCommunityPolicing(boolean on) { apply(s -> GameEngine.setCommunityPolicing(s, on)); }
    public void policeRaid(boolean success) { apply(s -> GameEngine.policeRaid(s, success)); }
    public void setCentralBankIndependence(boolean independent) { apply(s -> GameEngine.setCentralBankIndependence(s, independent)); }
    public void buildSeaWall() { apply(GameEngine::buildSeaWall); }
    public void investRuralDevelopment() { apply(GameEngine::investRuralDevelopment); }
    public void investUrbanPlanning() { apply(GameEngine::investUrbanPlanning); }
    public void launchSatellite(boolean success) { apply(s -> GameEngine.launchSatellite(s, success)); }

    // Round 72
    public void setPressPolicy(boolean free) { apply(s -> GameEngine.setPressPolicy(s, free)); }
    public void appointJustice(boolean impartial) { apply(s -> GameEngine.appointJustice(s, impartial)); }
    public void plantForests() { apply(GameEngine::plantForests); }
    public void investBiotech() { apply(GameEngine::investBiotech); }
    public void currencyIntervention() { apply(GameEngine::currencyIntervention); }
    public void buildFactories() { apply(GameEngine::buildFactories); }

    // Round 73
    public void setFamilyIncentives(boolean on) { apply(s -> GameEngine.setFamilyIncentives(s, on)); }
    public void buildHospital() { apply(GameEngine::buildHospital); }
    public void regulateBigTech() { apply(GameEngine::regulateBigTech); }
    public void deregulateBigTech() { apply(GameEngine::deregulateBigTech); }
    public void fundInclusionProgram() { apply(GameEngine::fundInclusionProgram); }
    public void setFishingQuota(int quota) { apply(s -> GameEngine.setFishingQuota(s, quota)); }
    public void launchMoonMission(boolean success) { apply(s -> GameEngine.launchMoonMission(s, success)); }
    public void investSpaceProgram() { apply(GameEngine::investSpaceProgram); }

    // Round 74
    public void buildNuclearPlant() { apply(GameEngine::buildNuclearPlant); }
    public void enactLandReform() { apply(GameEngine::enactLandReform); }
    public void runWellnessCampaign() { apply(GameEngine::runWellnessCampaign); }
    public void expandFinancialInclusion() { apply(GameEngine::expandFinancialInclusion); }
    public void holdInterfaithDialogue() { apply(GameEngine::holdInterfaithDialogue); }
    public void investArtsScene() { apply(GameEngine::investArtsScene); }
    public void holdArtsGala(boolean dazzling) { apply(s -> GameEngine.holdArtsGala(s, dazzling)); }

    // Round 75
    public void buildHighSpeedRail() { apply(GameEngine::buildHighSpeedRail); }
    public void establishSez() { apply(GameEngine::establishSez); }
    public void setCarbonTax(int level) { apply(s -> GameEngine.setCarbonTax(s, level)); }
    public void promoteTalentVisa() { apply(GameEngine::promoteTalentVisa); }
    public void setAnticorruptionAgency(boolean on) { apply(s -> GameEngine.setAnticorruptionAgency(s, on)); }
    public void reformElections() { apply(GameEngine::reformElections); }

    // Read-only previews for live UI meters
    public int battleWinChance(String opp, int army, int navy, int air) {
        GameState s = stateLive.getValue();
        return s == null ? 0 : GameEngine.battleWinChance(s, opp, army, navy, air);
    }
    public int treatyAcceptChance(String withId, int sweetenerM) {
        GameState s = stateLive.getValue();
        return s == null ? 0 : GameEngine.treatyAcceptChance(s, withId, sweetenerM);
    }

    // Roulette returns an outcome code; apply state + return for UI animation
    public int spinPolicyRoulette() {
        GameState s = stateLive.getValue();
        if (s == null) return -1;
        int outcome = GameEngine.spinPolicyRoulette(s);
        stateLive.setValue(s);
        saveRepo.save(s);
        return outcome;
    }

    public void resolveEvent(String eventId, int choiceIndex) {
        GameState s = stateLive.getValue();
        if (s == null) return;
        GameEngine.resolveEvent(s, eventId, choiceIndex);
        stateLive.setValue(s);
        saveRepo.save(s);
    }

    // ===== Cloud sync =====

    public void uploadCloud(Runnable onDone) {
        GameState s = stateLive.getValue();
        if (s == null) { toastLive.setValue("No save to upload"); return; }
        loadingLive.setValue(true);
        firebaseRepo.upload(s, (v, err) -> {
            loadingLive.postValue(false);
            toastLive.postValue(err == null ? "Uploaded to cloud" : ("Upload failed: " + err));
            if (onDone != null) onDone.run();
        });
    }

    public void listCloud(FirebaseRepository.Callback<List<CloudSaveSummary>> cb) {
        loadingLive.setValue(true);
        firebaseRepo.listCloudSaves((v, err) -> {
            loadingLive.postValue(false);
            cb.onResult(v, err);
        });
    }

    public void downloadCloud(String saveId, Runnable onDone) {
        loadingLive.setValue(true);
        firebaseRepo.download(saveId, (s, err) -> {
            loadingLive.postValue(false);
            if (err != null || s == null) {
                toastLive.postValue("Download failed: " + (err == null ? "not found" : err));
            } else {
                stateLive.postValue(s);
                saveRepo.save(s);
                toastLive.postValue("Save loaded from cloud");
            }
            if (onDone != null) onDone.run();
        });
    }

    // Round 76 — interactive minigames
    public void resolveCoinFlip(boolean pickedHeads, boolean landedHeads) {
        apply(s -> GameEngine.resolveCoinFlip(s, pickedHeads, landedHeads));
    }
    public void resolveCabinetVote(int yesVotes) {
        apply(s -> GameEngine.resolveCabinetVote(s, yesVotes));
    }
    public void resolveLotteryPick(int matches) {
        apply(s -> GameEngine.resolveLotteryPick(s, matches));
    }
    public void resolvePressQuiz(int correct) {
        apply(s -> GameEngine.resolvePressQuiz(s, correct));
    }
    public void resolveDiceDiplomacy(int diceSum) {
        apply(s -> GameEngine.resolveDiceDiplomacy(s, diceSum));
    }
    public void resolveOracle(int verdict) {
        apply(s -> GameEngine.resolveOracle(s, verdict));
    }

    // Round 77 — interactive minigames
    public void resolveDartTournament(int score) { apply(s -> GameEngine.resolveDartTournament(s, score)); }
    public void resolveBalloonPop(boolean lucky) { apply(s -> GameEngine.resolveBalloonPop(s, lucky)); }
    public void resolveCharmGrid(int found) { apply(s -> GameEngine.resolveCharmGrid(s, found)); }
    public void resolveParade(boolean perfect) { apply(s -> GameEngine.resolveParade(s, perfect)); }
    public void resolveStatue(int criticScore) { apply(s -> GameEngine.resolveStatue(s, criticScore)); }
    public void resolveThemePark(int attractionPower) { apply(s -> GameEngine.resolveThemePark(s, attractionPower)); }

    // Round 78 — interactive minigames
    public void resolvePancakeFlip(int perfect) { apply(s -> GameEngine.resolvePancakeFlip(s, perfect)); }
    public void resolveDerby(long bet, boolean won, int payoutMult) { apply(s -> GameEngine.resolveDerby(s, bet, won, payoutMult)); }
    public void resolveSkydive(int outcome) { apply(s -> GameEngine.resolveSkydive(s, outcome)); }
    public void resolveKaraoke(int chemistry) { apply(s -> GameEngine.resolveKaraoke(s, chemistry)); }
    public void resolveMixology(int matches) { apply(s -> GameEngine.resolveMixology(s, matches)); }
    public void resolveCircus(int boxOffice) { apply(s -> GameEngine.resolveCircus(s, boxOffice)); }

    // Round 79 — interactive minigames
    public void resolveFishingTournament(int catches) { apply(s -> GameEngine.resolveFishingTournament(s, catches)); }
    public void resolveWilliamTell(int hits) { apply(s -> GameEngine.resolveWilliamTell(s, hits)); }
    public void resolveHeliTour(int crowdScore) { apply(s -> GameEngine.resolveHeliTour(s, crowdScore)); }
    public void resolveWineTasting(int correct) { apply(s -> GameEngine.resolveWineTasting(s, correct)); }
    public void resolveFalconry(boolean perfect) { apply(s -> GameEngine.resolveFalconry(s, perfect)); }
    public void resolveMasquerade(int charm) { apply(s -> GameEngine.resolveMasquerade(s, charm)); }

    // Round 80 — interactive minigames
    public void resolveGrandPrix(int perfectCorners) { apply(s -> GameEngine.resolveGrandPrix(s, perfectCorners)); }
    public void resolveRoyalHunt(boolean caught) { apply(s -> GameEngine.resolveRoyalHunt(s, caught)); }
    public void resolveCourtTrial(int correct) { apply(s -> GameEngine.resolveCourtTrial(s, correct)); }
    public void resolveAnthemMemory(boolean perfect) { apply(s -> GameEngine.resolveAnthemMemory(s, perfect)); }
    public void resolveTournament(int roundsWon) { apply(s -> GameEngine.resolveTournament(s, roundsWon)); }
    public void resolveStargazing(int harmony) { apply(s -> GameEngine.resolveStargazing(s, harmony)); }

    // Round 81 — interactive minigames
    public void resolveRocketLaunch(boolean success) { apply(s -> GameEngine.resolveRocketLaunch(s, success)); }
    public void resolveStateDinner(int criticScore) { apply(s -> GameEngine.resolveStateDinner(s, criticScore)); }
    public void resolveCastleSiege(int defenseScore) { apply(s -> GameEngine.resolveCastleSiege(s, defenseScore)); }
    public void resolveKiteFestival(int matchScore) { apply(s -> GameEngine.resolveKiteFestival(s, matchScore)); }
    public void resolveDragonEgg(boolean hatched) { apply(s -> GameEngine.resolveDragonEgg(s, hatched)); }
    public void resolveVolcanoCrisis(int wisdom) { apply(s -> GameEngine.resolveVolcanoCrisis(s, wisdom)); }

    // Round 82 — interactive minigames
    public void resolveNavalReview(int score) { apply(s -> GameEngine.resolveNavalReview(s, score)); }
    public void resolvePantomime(int correct) { apply(s -> GameEngine.resolvePantomime(s, correct)); }
    public void resolveTeaCeremony(boolean perfect) { apply(s -> GameEngine.resolveTeaCeremony(s, perfect)); }
    public void resolveGardenDesign(int harmony) { apply(s -> GameEngine.resolveGardenDesign(s, harmony)); }
    public void resolveZooExhibit(int draw) { apply(s -> GameEngine.resolveZooExhibit(s, draw)); }
    public void resolveMagicShow(int wow) { apply(s -> GameEngine.resolveMagicShow(s, wow)); }

    // Round 83 — interactive minigames
    public void resolveIceCream(int rating) { apply(s -> GameEngine.resolveIceCream(s, rating)); }
    public void resolveBobsled(int cleanTurns) { apply(s -> GameEngine.resolveBobsled(s, cleanTurns)); }
    public void resolveCaravan(int profitTier) { apply(s -> GameEngine.resolveCaravan(s, profitTier)); }
    public void resolveSwimMeet(int medals) { apply(s -> GameEngine.resolveSwimMeet(s, medals)); }
    public void resolveSummitClimb(boolean summited) { apply(s -> GameEngine.resolveSummitClimb(s, summited)); }
    public void resolveHoneyHarvest(int perfectSteps) { apply(s -> GameEngine.resolveHoneyHarvest(s, perfectSteps)); }

    // Round 84 — interactive minigames
    public void resolveOrchestra(int harmony) { apply(s -> GameEngine.resolveOrchestra(s, harmony)); }
    public void resolveHighSpeedLine(int ridership) { apply(s -> GameEngine.resolveHighSpeedLine(s, ridership)); }
    public void resolveCoinMint(int beauty) { apply(s -> GameEngine.resolveCoinMint(s, beauty)); }
    public void resolveArcade(int wins) { apply(s -> GameEngine.resolveArcade(s, wins)); }
    public void resolveFilibuster(boolean perfect) { apply(s -> GameEngine.resolveFilibuster(s, perfect)); }
    public void resolveBazaar(int wins) { apply(s -> GameEngine.resolveBazaar(s, wins)); }

    // Round 85 — interactive minigames
    public void resolveAirshow(int perfect) { apply(s -> GameEngine.resolveAirshow(s, perfect)); }
    public void resolveMural(int harmony) { apply(s -> GameEngine.resolveMural(s, harmony)); }
    public void resolveBakery(boolean perfect) { apply(s -> GameEngine.resolveBakery(s, perfect)); }
    public void resolvePilgrimage(int correctPaths) { apply(s -> GameEngine.resolvePilgrimage(s, correctPaths)); }
    public void resolveArchaeology(int richness) { apply(s -> GameEngine.resolveArchaeology(s, richness)); }
    public void resolvePinball(int multiplier) { apply(s -> GameEngine.resolvePinball(s, multiplier)); }

    // Round 86 — interactive minigames
    public void resolveChiliCookoff(int rating) { apply(s -> GameEngine.resolveChiliCookoff(s, rating)); }
    public void resolveDroneDisplay(int wow) { apply(s -> GameEngine.resolveDroneDisplay(s, wow)); }
    public void resolveRoast(int hits) { apply(s -> GameEngine.resolveRoast(s, hits)); }
    public void resolveTourDeNation(int podium) { apply(s -> GameEngine.resolveTourDeNation(s, podium)); }
    public void resolveAuction(int wins, long spent) { apply(s -> GameEngine.resolveAuction(s, wins, spent)); }
    public void resolveSpaTreatment(int harmony) { apply(s -> GameEngine.resolveSpaTreatment(s, harmony)); }

    // Round 87 — interactive minigames
    public void resolveBlacksmith(int perfect) { apply(s -> GameEngine.resolveBlacksmith(s, perfect)); }
    public void resolveTrainHeist(int defeated) { apply(s -> GameEngine.resolveTrainHeist(s, defeated)); }
    public void resolveButterfly(int wings) { apply(s -> GameEngine.resolveButterfly(s, wings)); }
    public void resolveTreasureHunt(int chests) { apply(s -> GameEngine.resolveTreasureHunt(s, chests)); }
    public void resolveMirrorMaze(boolean escaped) { apply(s -> GameEngine.resolveMirrorMaze(s, escaped)); }
    public void resolveDisasterConvoy(int correct) { apply(s -> GameEngine.resolveDisasterConvoy(s, correct)); }

    // Round 88 — interactive minigames
    public void resolveObservatory(int score) { apply(s -> GameEngine.resolveObservatory(s, score)); }
    public void resolveTapestry(boolean perfect) { apply(s -> GameEngine.resolveTapestry(s, perfect)); }
    public void resolvePottery(int perfect) { apply(s -> GameEngine.resolvePottery(s, perfect)); }
    public void resolvePenPal(int correctTones) { apply(s -> GameEngine.resolvePenPal(s, correctTones)); }
    public void resolveMarchingBand(int score) { apply(s -> GameEngine.resolveMarchingBand(s, score)); }
    public void resolveHarvestFestival(int bounty) { apply(s -> GameEngine.resolveHarvestFestival(s, bounty)); }

    // Round 89 — interactive minigames
    public void resolveDemolition(int crashes) { apply(s -> GameEngine.resolveDemolition(s, crashes)); }
    public void resolveCurling(int inHouse) { apply(s -> GameEngine.resolveCurling(s, inHouse)); }
    public void resolveRollerDisco(int hype) { apply(s -> GameEngine.resolveRollerDisco(s, hype)); }
    public void resolveIndieFilm(int juryScore) { apply(s -> GameEngine.resolveIndieFilm(s, juryScore)); }
    public void resolveScooterTour(int correct) { apply(s -> GameEngine.resolveScooterTour(s, correct)); }
    public void resolveYogaRetreat(int perfect) { apply(s -> GameEngine.resolveYogaRetreat(s, perfect)); }

    // Round 90 — interactive minigames
    public void resolveSubRescue(boolean success) { apply(s -> GameEngine.resolveSubRescue(s, success)); }
    public void resolveVolleyball(int points) { apply(s -> GameEngine.resolveVolleyball(s, points)); }
    public void resolveRobotics(int score) { apply(s -> GameEngine.resolveRobotics(s, score)); }
    public void resolveScienceFair(int score) { apply(s -> GameEngine.resolveScienceFair(s, score)); }
    public void resolveLumberjack(int wins) { apply(s -> GameEngine.resolveLumberjack(s, wins)); }
    public void resolveAsteroidMining(int yield) { apply(s -> GameEngine.resolveAsteroidMining(s, yield)); }

    // Round 91 — interactive minigames
    public void resolveVoiceAuditions(int correct) { apply(s -> GameEngine.resolveVoiceAuditions(s, correct)); }
    public void resolveChariotRace(int podium) { apply(s -> GameEngine.resolveChariotRace(s, podium)); }
    public void resolveAquarium(int chemistry) { apply(s -> GameEngine.resolveAquarium(s, chemistry)); }
    public void resolveTriviaNight(int correct) { apply(s -> GameEngine.resolveTriviaNight(s, correct)); }
    public void resolveVineyardHarvest(int perfect) { apply(s -> GameEngine.resolveVineyardHarvest(s, perfect)); }
    public void resolveSandMandala(boolean perfect) { apply(s -> GameEngine.resolveSandMandala(s, perfect)); }

    // Round 92 — interactive minigames
    public void resolveCrabCatch(int catches) { apply(s -> GameEngine.resolveCrabCatch(s, catches)); }
    public void resolveIceSculpting(int perfect) { apply(s -> GameEngine.resolveIceSculpting(s, perfect)); }
    public void resolveYoYo(int wow) { apply(s -> GameEngine.resolveYoYo(s, wow)); }
    public void resolveMountainTrain(int correct) { apply(s -> GameEngine.resolveMountainTrain(s, correct)); }
    public void resolveLanternFestival(int harmony) { apply(s -> GameEngine.resolveLanternFestival(s, harmony)); }
    public void resolveBackgammon(int wins) { apply(s -> GameEngine.resolveBackgammon(s, wins)); }

    // Round 93 — interactive minigames
    public void resolveRegatta(int podium) { apply(s -> GameEngine.resolveRegatta(s, podium)); }
    public void resolveCoasterDesign(int thrill) { apply(s -> GameEngine.resolveCoasterDesign(s, thrill)); }
    public void resolveDinoPark(int balance) { apply(s -> GameEngine.resolveDinoPark(s, balance)); }
    public void resolveMonasteryChants(boolean perfect) { apply(s -> GameEngine.resolveMonasteryChants(s, perfect)); }
    public void resolveBuskersFestival(int vibe) { apply(s -> GameEngine.resolveBuskersFestival(s, vibe)); }
    public void resolveBoxingMatch(int wins) { apply(s -> GameEngine.resolveBoxingMatch(s, wins)); }

    // Round 94 — interactive minigames
    public void resolveBalloonRace(int legs) { apply(s -> GameEngine.resolveBalloonRace(s, legs)); }
    public void resolveHonorGuard(boolean perfect) { apply(s -> GameEngine.resolveHonorGuard(s, perfect)); }
    public void resolveSunflowerMaze(boolean reached) { apply(s -> GameEngine.resolveSunflowerMaze(s, reached)); }
    public void resolveJazzJam(int groove) { apply(s -> GameEngine.resolveJazzJam(s, groove)); }
    public void resolveOffRoadRally(int podium) { apply(s -> GameEngine.resolveOffRoadRally(s, podium)); }
    public void resolveCrossbow(int hits) { apply(s -> GameEngine.resolveCrossbow(s, hits)); }

    // Round 95 — interactive minigames
    public void resolveSushiMaster(int matches) { apply(s -> GameEngine.resolveSushiMaster(s, matches)); }
    public void resolvePoloMatch(int goals) { apply(s -> GameEngine.resolvePoloMatch(s, goals)); }
    public void resolveSymphony(int score) { apply(s -> GameEngine.resolveSymphony(s, score)); }
    public void resolveMarsMission(int clean) { apply(s -> GameEngine.resolveMarsMission(s, clean)); }
    public void resolveWingsuit(int clean) { apply(s -> GameEngine.resolveWingsuit(s, clean)); }
    public void resolveSandCastle(int perfect) { apply(s -> GameEngine.resolveSandCastle(s, perfect)); }

    // Round 96 — interactive minigames
    public void resolveDolphinShow(int wow) { apply(s -> GameEngine.resolveDolphinShow(s, wow)); }
    public void resolveBonsai(int perfect) { apply(s -> GameEngine.resolveBonsai(s, perfect)); }
    public void resolveRapBattle(int wins) { apply(s -> GameEngine.resolveRapBattle(s, wins)); }
    public void resolveSlalom(int clean) { apply(s -> GameEngine.resolveSlalom(s, clean)); }
    public void resolvePagoda(boolean perfect) { apply(s -> GameEngine.resolvePagoda(s, perfect)); }
    public void resolveGlassBlowing(int perfect) { apply(s -> GameEngine.resolveGlassBlowing(s, perfect)); }

    // Round 97 — interactive minigames
    public void resolveMuseumAcq(int curation) { apply(s -> GameEngine.resolveMuseumAcq(s, curation)); }
    public void resolveIceHockey(int goals) { apply(s -> GameEngine.resolveIceHockey(s, goals)); }
    public void resolveSkylinePhoto(int wow) { apply(s -> GameEngine.resolveSkylinePhoto(s, wow)); }
    public void resolveStainedGlass(int harmony) { apply(s -> GameEngine.resolveStainedGlass(s, harmony)); }
    public void resolveMatryoshka(int perfect) { apply(s -> GameEngine.resolveMatryoshka(s, perfect)); }
    public void resolveSurfContest(int score) { apply(s -> GameEngine.resolveSurfContest(s, score)); }

    // Round 98 — interactive minigames
    public void resolveCalligraphy(int perfect) { apply(s -> GameEngine.resolveCalligraphy(s, perfect)); }
    public void resolveDebate(int correct) { apply(s -> GameEngine.resolveDebate(s, correct)); }
    public void resolveEditorial(int score) { apply(s -> GameEngine.resolveEditorial(s, score)); }
    public void resolveOrigami(boolean perfect) { apply(s -> GameEngine.resolveOrigami(s, perfect)); }
    public void resolveGeyserPark(int wow) { apply(s -> GameEngine.resolveGeyserPark(s, wow)); }
    public void resolveBouldering(int clean) { apply(s -> GameEngine.resolveBouldering(s, clean)); }

    // Round 99 — interactive minigames
    public void resolveCathedralBells(int perfect) { apply(s -> GameEngine.resolveCathedralBells(s, perfect)); }
    public void resolveDressage(int perfect) { apply(s -> GameEngine.resolveDressage(s, perfect)); }
    public void resolveFencing(int wins) { apply(s -> GameEngine.resolveFencing(s, wins)); }
    public void resolveMushroomForage(int safe) { apply(s -> GameEngine.resolveMushroomForage(s, safe)); }
    public void resolveDragonBoat(int podium) { apply(s -> GameEngine.resolveDragonBoat(s, podium)); }
    public void resolveSafari(int balance) { apply(s -> GameEngine.resolveSafari(s, balance)); }

    // Round 100 — interactive minigames
    public void resolvePodcast(int score) { apply(s -> GameEngine.resolvePodcast(s, score)); }
    public void resolveMarathon(int perfect) { apply(s -> GameEngine.resolveMarathon(s, perfect)); }
    public void resolveSteamLoco(int perfect) { apply(s -> GameEngine.resolveSteamLoco(s, perfect)); }
    public void resolveSatConstellation(int coverage) { apply(s -> GameEngine.resolveSatConstellation(s, coverage)); }
    public void resolveSwatDrill(int perfect) { apply(s -> GameEngine.resolveSwatDrill(s, perfect)); }
    public void resolveCoopFounding(int score) { apply(s -> GameEngine.resolveCoopFounding(s, score)); }

    // Round 101 — interactive minigames
    public void resolveBullfight(int clean) { apply(s -> GameEngine.resolveBullfight(s, clean)); }
    public void resolveAkashicLib(int score) { apply(s -> GameEngine.resolveAkashicLib(s, score)); }
    public void resolveTriathlon(int perfect) { apply(s -> GameEngine.resolveTriathlon(s, perfect)); }
    public void resolveAuroraFestival(int harmony) { apply(s -> GameEngine.resolveAuroraFestival(s, harmony)); }
    public void resolveSteeplechase(int clean) { apply(s -> GameEngine.resolveSteeplechase(s, clean)); }
    public void resolveBmxPark(int wow) { apply(s -> GameEngine.resolveBmxPark(s, wow)); }

    // Round 102 — interactive minigames
    public void resolveBugler(int perfect) { apply(s -> GameEngine.resolveBugler(s, perfect)); }
    public void resolveFireworks(int wow) { apply(s -> GameEngine.resolveFireworks(s, wow)); }
    public void resolveLatteArt(int perfect) { apply(s -> GameEngine.resolveLatteArt(s, perfect)); }
    public void resolveEagleRehab(int correct) { apply(s -> GameEngine.resolveEagleRehab(s, correct)); }
    public void resolveWhaleWatch(int sightings) { apply(s -> GameEngine.resolveWhaleWatch(s, sightings)); }
    public void resolvePinata(int hits) { apply(s -> GameEngine.resolvePinata(s, hits)); }

    // Round 103 — interactive minigames
    public void resolveVrArcade(int score) { apply(s -> GameEngine.resolveVrArcade(s, score)); }
    public void resolveStupa(boolean perfect) { apply(s -> GameEngine.resolveStupa(s, perfect)); }
    public void resolveShowJumping(int clean) { apply(s -> GameEngine.resolveShowJumping(s, clean)); }
    public void resolveHotPepper(int survived) { apply(s -> GameEngine.resolveHotPepper(s, survived)); }
    public void resolveCableCar(int perfect) { apply(s -> GameEngine.resolveCableCar(s, perfect)); }
    public void resolveSkydiveForm(int held) { apply(s -> GameEngine.resolveSkydiveForm(s, held)); }

    // Round 104 — interactive minigames
    public void resolveCricketMatch(int runs) { apply(s -> GameEngine.resolveCricketMatch(s, runs)); }
    public void resolveBaseJump(int clean) { apply(s -> GameEngine.resolveBaseJump(s, clean)); }
    public void resolveSteampunkFest(int wow) { apply(s -> GameEngine.resolveSteampunkFest(s, wow)); }
    public void resolveSandGarden(int perfect) { apply(s -> GameEngine.resolveSandGarden(s, perfect)); }
    public void resolveTramcar(int score) { apply(s -> GameEngine.resolveTramcar(s, score)); }
    public void resolveCarillon(int perfect) { apply(s -> GameEngine.resolveCarillon(s, perfect)); }

    // Round 105 — interactive minigames
    public void resolveViolinMaker(int perfect) { apply(s -> GameEngine.resolveViolinMaker(s, perfect)); }
    public void resolveCastleTour(int score) { apply(s -> GameEngine.resolveCastleTour(s, score)); }
    public void resolveStonemason(int perfect) { apply(s -> GameEngine.resolveStonemason(s, perfect)); }
    public void resolveMonasteryBrew(int perfect) { apply(s -> GameEngine.resolveMonasteryBrew(s, perfect)); }
    public void resolveBeatBox(int wins) { apply(s -> GameEngine.resolveBeatBox(s, wins)); }
    public void resolveCavalryCharge(int correct) { apply(s -> GameEngine.resolveCavalryCharge(s, correct)); }

    // Round 106 — interactive minigames
    public void resolveLighthouse(boolean perfect) { apply(s -> GameEngine.resolveLighthouse(s, perfect)); }
    public void resolveCrosswordFinal(int correct) { apply(s -> GameEngine.resolveCrosswordFinal(s, correct)); }
    public void resolveAquariumFeed(int correct) { apply(s -> GameEngine.resolveAquariumFeed(s, correct)); }
    public void resolveQuillSale(int score) { apply(s -> GameEngine.resolveQuillSale(s, score)); }
    public void resolvePipeOrgan(int perfect) { apply(s -> GameEngine.resolvePipeOrgan(s, perfect)); }
    public void resolveArchitecture(int score) { apply(s -> GameEngine.resolveArchitecture(s, score)); }

    // Round 107 — interactive minigames
    public void resolveSyncSwim(int perfect) { apply(s -> GameEngine.resolveSyncSwim(s, perfect)); }
    public void resolveTalkShow(int correct) { apply(s -> GameEngine.resolveTalkShow(s, correct)); }
    public void resolveAntiqueAppraisal(int correct) { apply(s -> GameEngine.resolveAntiqueAppraisal(s, correct)); }
    public void resolveMaglev(int perfect) { apply(s -> GameEngine.resolveMaglev(s, perfect)); }
    public void resolveTightrope(int balanced) { apply(s -> GameEngine.resolveTightrope(s, balanced)); }
    public void resolveSpaceTourism(int demand) { apply(s -> GameEngine.resolveSpaceTourism(s, demand)); }

    // Round 108 — interactive minigames
    public void resolvePenguinMigration(int correct) { apply(s -> GameEngine.resolvePenguinMigration(s, correct)); }
    public void resolvePicklePack(int score) { apply(s -> GameEngine.resolvePicklePack(s, score)); }
    public void resolvePonyExpress(int delivered) { apply(s -> GameEngine.resolvePonyExpress(s, delivered)); }
    public void resolveMiningCart(int safe) { apply(s -> GameEngine.resolveMiningCart(s, safe)); }
    public void resolveChildrensChoir(int perfect) { apply(s -> GameEngine.resolveChildrensChoir(s, perfect)); }
    public void resolveGeisha(int perfect) { apply(s -> GameEngine.resolveGeisha(s, perfect)); }

    // Round 109 — interactive minigames
    public void resolveTigerPatrol(int correct) { apply(s -> GameEngine.resolveTigerPatrol(s, correct)); }
    public void resolveFresco(int perfect) { apply(s -> GameEngine.resolveFresco(s, perfect)); }
    public void resolveTreePlanting(int score) { apply(s -> GameEngine.resolveTreePlanting(s, score)); }
    public void resolveFolkDance(int wow) { apply(s -> GameEngine.resolveFolkDance(s, wow)); }
    public void resolveSkeet(int hits) { apply(s -> GameEngine.resolveSkeet(s, hits)); }
    public void resolveEmbroidery(int perfect) { apply(s -> GameEngine.resolveEmbroidery(s, perfect)); }

    // Round 110 — interactive minigames
    public void resolveTrickRiding(int clean) { apply(s -> GameEngine.resolveTrickRiding(s, clean)); }
    public void resolveLawnBowling(int close) { apply(s -> GameEngine.resolveLawnBowling(s, close)); }
    public void resolveSalsaCookoff(int matches) { apply(s -> GameEngine.resolveSalsaCookoff(s, matches)); }
    public void resolvePearlHarvest(int gems) { apply(s -> GameEngine.resolvePearlHarvest(s, gems)); }
    public void resolveHangGliding(int clean) { apply(s -> GameEngine.resolveHangGliding(s, clean)); }
    public void resolveCarouselBuild(boolean perfect) { apply(s -> GameEngine.resolveCarouselBuild(s, perfect)); }

    // Round 111 — interactive minigames
    public void resolveFieldHockey(int goals) { apply(s -> GameEngine.resolveFieldHockey(s, goals)); }
    public void resolveSeaShanty(int perfect) { apply(s -> GameEngine.resolveSeaShanty(s, perfect)); }
    public void resolveStatueCast(boolean perfect) { apply(s -> GameEngine.resolveStatueCast(s, perfect)); }
    public void resolvePhotoSafari(int wow) { apply(s -> GameEngine.resolvePhotoSafari(s, wow)); }
    public void resolveRadioDrama(int score) { apply(s -> GameEngine.resolveRadioDrama(s, score)); }
    public void resolveLacquerBox(int perfect) { apply(s -> GameEngine.resolveLacquerBox(s, perfect)); }

    // Round 112 — interactive minigames
    public void resolveSledDog(int podium) { apply(s -> GameEngine.resolveSledDog(s, podium)); }
    public void resolveMountedArchery(int hits) { apply(s -> GameEngine.resolveMountedArchery(s, hits)); }
    public void resolveBbqSauce(int matches) { apply(s -> GameEngine.resolveBbqSauce(s, matches)); }
    public void resolveSkeeBall(int hits) { apply(s -> GameEngine.resolveSkeeBall(s, hits)); }
    public void resolveSuggestionBox(int correct) { apply(s -> GameEngine.resolveSuggestionBox(s, correct)); }
    public void resolveWaxSeal(int perfect) { apply(s -> GameEngine.resolveWaxSeal(s, perfect)); }

    // Round 113 — interactive minigames
    public void resolveMosqueRestore(int perfect) { apply(s -> GameEngine.resolveMosqueRestore(s, perfect)); }
    public void resolveSolarSail(int perfect) { apply(s -> GameEngine.resolveSolarSail(s, perfect)); }
    public void resolveTeaPick(int matches) { apply(s -> GameEngine.resolveTeaPick(s, matches)); }
    public void resolveAerialAcro(int clean) { apply(s -> GameEngine.resolveAerialAcro(s, clean)); }
    public void resolvePitStop(int perfect) { apply(s -> GameEngine.resolvePitStop(s, perfect)); }
    public void resolveMarbleQuarry(int perfect) { apply(s -> GameEngine.resolveMarbleQuarry(s, perfect)); }

    // Round 114 — interactive minigames
    public void resolveSeaLion(int wow) { apply(s -> GameEngine.resolveSeaLion(s, wow)); }
    public void resolveGardenTea(int harmony) { apply(s -> GameEngine.resolveGardenTea(s, harmony)); }
    public void resolveCustoms(int correct) { apply(s -> GameEngine.resolveCustoms(s, correct)); }
    public void resolveCliffDive(int perfect) { apply(s -> GameEngine.resolveCliffDive(s, perfect)); }
    public void resolveJadeCarving(int perfect) { apply(s -> GameEngine.resolveJadeCarving(s, perfect)); }
    public void resolveBeerHall(int score) { apply(s -> GameEngine.resolveBeerHall(s, score)); }

    // Round 115 — interactive minigames
    public void resolveSubwayBuild(int ridership) { apply(s -> GameEngine.resolveSubwayBuild(s, ridership)); }
    public void resolveHorseWhisperer(int calmed) { apply(s -> GameEngine.resolveHorseWhisperer(s, calmed)); }
    public void resolveHeliRescue(int saved) { apply(s -> GameEngine.resolveHeliRescue(s, saved)); }
    public void resolveTurtleNesting(int hatched) { apply(s -> GameEngine.resolveTurtleNesting(s, hatched)); }
    public void resolveFashionWeek(int wow) { apply(s -> GameEngine.resolveFashionWeek(s, wow)); }
    public void resolvePolkaBand(int perfect) { apply(s -> GameEngine.resolvePolkaBand(s, perfect)); }

    // Round 116 — interactive minigames
    public void resolveKnifeThrowing(int hits) { apply(s -> GameEngine.resolveKnifeThrowing(s, hits)); }
    public void resolveFoxHunt(int correct) { apply(s -> GameEngine.resolveFoxHunt(s, correct)); }
    public void resolveTrebuchet(int hits) { apply(s -> GameEngine.resolveTrebuchet(s, hits)); }
    public void resolveLotusPond(int harmony) { apply(s -> GameEngine.resolveLotusPond(s, harmony)); }
    public void resolveDragonDance(int perfect) { apply(s -> GameEngine.resolveDragonDance(s, perfect)); }
    public void resolveIronChef(int matches) { apply(s -> GameEngine.resolveIronChef(s, matches)); }

    // Round 117 — interactive minigames
    public void resolveDrumCircle(int perfect) { apply(s -> GameEngine.resolveDrumCircle(s, perfect)); }
    public void resolveBridgeEng(int perfect) { apply(s -> GameEngine.resolveBridgeEng(s, perfect)); }
    public void resolveCatCafe(int charm) { apply(s -> GameEngine.resolveCatCafe(s, charm)); }
    public void resolveFunicular(int perfect) { apply(s -> GameEngine.resolveFunicular(s, perfect)); }
    public void resolveSkyLantern(int perfect) { apply(s -> GameEngine.resolveSkyLantern(s, perfect)); }
    public void resolveDiscGolf(int birdies) { apply(s -> GameEngine.resolveDiscGolf(s, birdies)); }

    // Round 118 — interactive minigames
    public void resolveJoust(int wins) { apply(s -> GameEngine.resolveJoust(s, wins)); }
    public void resolveApothecary(int matches) { apply(s -> GameEngine.resolveApothecary(s, matches)); }
    public void resolveSpiceMarket(int correct) { apply(s -> GameEngine.resolveSpiceMarket(s, correct)); }
    public void resolveLunarRover(int perfect) { apply(s -> GameEngine.resolveLunarRover(s, perfect)); }
    public void resolveMariachi(int perfect) { apply(s -> GameEngine.resolveMariachi(s, perfect)); }
    public void resolveWaxMuseum(int score) { apply(s -> GameEngine.resolveWaxMuseum(s, score)); }

    // Round 119 — interactive minigames
    public void resolveSnowFort(int wins) { apply(s -> GameEngine.resolveSnowFort(s, wins)); }
    public void resolveSnakeCharmer(int perfect) { apply(s -> GameEngine.resolveSnakeCharmer(s, perfect)); }
    public void resolveWindFarm(int output) { apply(s -> GameEngine.resolveWindFarm(s, output)); }
    public void resolveReefRestore(int health) { apply(s -> GameEngine.resolveReefRestore(s, health)); }
    public void resolvePastaMaster(int matches) { apply(s -> GameEngine.resolvePastaMaster(s, matches)); }
    public void resolveChocolateFactory(int score) { apply(s -> GameEngine.resolveChocolateFactory(s, score)); }

    // Round 120 — interactive minigames
    public void resolveDroneDelivery(int delivered) { apply(s -> GameEngine.resolveDroneDelivery(s, delivered)); }
    public void resolveBirdwatching(int harmony) { apply(s -> GameEngine.resolveBirdwatching(s, harmony)); }
    public void resolvePublicLibrary(int score) { apply(s -> GameEngine.resolvePublicLibrary(s, score)); }
    public void resolveNavalAcademy(int perfect) { apply(s -> GameEngine.resolveNavalAcademy(s, perfect)); }
    public void resolveLighthouseWatch(int perfect) { apply(s -> GameEngine.resolveLighthouseWatch(s, perfect)); }
    public void resolveCoffeeTasting(int perfect) { apply(s -> GameEngine.resolveCoffeeTasting(s, perfect)); }

    // Round 121 — interactive minigames
    public void resolveCampingTrip(int comfort) { apply(s -> GameEngine.resolveCampingTrip(s, comfort)); }
    public void resolveWeddingOfficiant(boolean perfect) { apply(s -> GameEngine.resolveWeddingOfficiant(s, perfect)); }
    public void resolveGymRoutine(int perfect) { apply(s -> GameEngine.resolveGymRoutine(s, perfect)); }
    public void resolveTelegraph(int perfect) { apply(s -> GameEngine.resolveTelegraph(s, perfect)); }
    public void resolvePretzelVendor(int score) { apply(s -> GameEngine.resolvePretzelVendor(s, score)); }
    public void resolveDiorama(int perfect) { apply(s -> GameEngine.resolveDiorama(s, perfect)); }

    // Round 122 — interactive minigames
    public void resolveFlorist(int harmony) { apply(s -> GameEngine.resolveFlorist(s, harmony)); }
    public void resolveCoachman(int perfect) { apply(s -> GameEngine.resolveCoachman(s, perfect)); }
    public void resolveWatercolor(int perfect) { apply(s -> GameEngine.resolveWatercolor(s, perfect)); }
    public void resolveFlyTying(int perfect) { apply(s -> GameEngine.resolveFlyTying(s, perfect)); }
    public void resolveEngineerApp(int perfect) { apply(s -> GameEngine.resolveEngineerApp(s, perfect)); }
    public void resolveDroneSquad(int perfect) { apply(s -> GameEngine.resolveDroneSquad(s, perfect)); }

    // Round 123 — interactive minigames
    public void resolveGameNight(int fun) { apply(s -> GameEngine.resolveGameNight(s, fun)); }
    public void resolveConfessional(int correct) { apply(s -> GameEngine.resolveConfessional(s, correct)); }
    public void resolveOtterPup(int score) { apply(s -> GameEngine.resolveOtterPup(s, score)); }
    public void resolveChimneySweep(int perfect) { apply(s -> GameEngine.resolveChimneySweep(s, perfect)); }
    public void resolveBagpipe(int perfect) { apply(s -> GameEngine.resolveBagpipe(s, perfect)); }
    public void resolveHatMaker(int score) { apply(s -> GameEngine.resolveHatMaker(s, score)); }

    // Round 124 — interactive minigames
    public void resolvePostalSort(int correct) { apply(s -> GameEngine.resolvePostalSort(s, correct)); }
    public void resolveTownCrier(int correct) { apply(s -> GameEngine.resolveTownCrier(s, correct)); }
    public void resolveRangerPatrol(int correct) { apply(s -> GameEngine.resolveRangerPatrol(s, correct)); }
    public void resolveHotSpring(int harmony) { apply(s -> GameEngine.resolveHotSpring(s, harmony)); }
    public void resolveMapleTap(int perfect) { apply(s -> GameEngine.resolveMapleTap(s, perfect)); }
    public void resolveCheeseMaker(int score) { apply(s -> GameEngine.resolveCheeseMaker(s, score)); }

    // Round 125 — interactive minigames
    public void resolveHorseBreeding(int perfect) { apply(s -> GameEngine.resolveHorseBreeding(s, perfect)); }
    public void resolveEclipseWatch(int perfect) { apply(s -> GameEngine.resolveEclipseWatch(s, perfect)); }
    public void resolveStoryteller(int perfect) { apply(s -> GameEngine.resolveStoryteller(s, perfect)); }
    public void resolvePigeonLoft(int score) { apply(s -> GameEngine.resolvePigeonLoft(s, score)); }
    public void resolveChaiVendor(int matches) { apply(s -> GameEngine.resolveChaiVendor(s, matches)); }
    public void resolveBookbinder(int perfect) { apply(s -> GameEngine.resolveBookbinder(s, perfect)); }

    // Round 126 — interactive minigames
    public void resolveCarriageRestore(int perfect) { apply(s -> GameEngine.resolveCarriageRestore(s, perfect)); }
    public void resolveMusicBox(int perfect) { apply(s -> GameEngine.resolveMusicBox(s, perfect)); }
    public void resolveSnorkelTour(int sightings) { apply(s -> GameEngine.resolveSnorkelTour(s, sightings)); }
    public void resolveSpiceGarden(int harmony) { apply(s -> GameEngine.resolveSpiceGarden(s, harmony)); }
    public void resolveSnowmanFest(int charm) { apply(s -> GameEngine.resolveSnowmanFest(s, charm)); }
    public void resolveCartographer(int perfect) { apply(s -> GameEngine.resolveCartographer(s, perfect)); }

    // Round 127 — interactive minigames
    public void resolveSpeedSkate(int perfect) { apply(s -> GameEngine.resolveSpeedSkate(s, perfect)); }
    public void resolveVinylShop(int score) { apply(s -> GameEngine.resolveVinylShop(s, score)); }
    public void resolvePumpkinCarve(int perfect) { apply(s -> GameEngine.resolvePumpkinCarve(s, perfect)); }
    public void resolveWatchSmith(int perfect) { apply(s -> GameEngine.resolveWatchSmith(s, perfect)); }
    public void resolveToyWorkshop(int score) { apply(s -> GameEngine.resolveToyWorkshop(s, score)); }
    public void resolveBobaTea(int matches) { apply(s -> GameEngine.resolveBobaTea(s, matches)); }

    // Round 128 — interactive minigames
    public void resolveAppleCider(int perfect) { apply(s -> GameEngine.resolveAppleCider(s, perfect)); }
    public void resolveBirdCalling(int perfect) { apply(s -> GameEngine.resolveBirdCalling(s, perfect)); }
    public void resolveHandPies(int score) { apply(s -> GameEngine.resolveHandPies(s, score)); }
    public void resolveLockKey(int perfect) { apply(s -> GameEngine.resolveLockKey(s, perfect)); }
    public void resolveRibbonDance(int perfect) { apply(s -> GameEngine.resolveRibbonDance(s, perfect)); }
    public void resolveSpotlightOp(int perfect) { apply(s -> GameEngine.resolveSpotlightOp(s, perfect)); }

    // Round 129 — interactive minigames
    public void resolveMarineBiology(int perfect) { apply(s -> GameEngine.resolveMarineBiology(s, perfect)); }
    public void resolveQuiltBee(int perfect) { apply(s -> GameEngine.resolveQuiltBee(s, perfect)); }
    public void resolveDogShow(int score) { apply(s -> GameEngine.resolveDogShow(s, score)); }
    public void resolveBowMaker(int perfect) { apply(s -> GameEngine.resolveBowMaker(s, perfect)); }
    public void resolveStampDesigner(int score) { apply(s -> GameEngine.resolveStampDesigner(s, score)); }
    public void resolvePhotoStudio(int perfect) { apply(s -> GameEngine.resolvePhotoStudio(s, perfect)); }

    // Round 130 — interactive minigames
    public void resolveLacrosse(int goals) { apply(s -> GameEngine.resolveLacrosse(s, goals)); }
    public void resolveAquaponics(int perfect) { apply(s -> GameEngine.resolveAquaponics(s, perfect)); }
    public void resolveSubTour(int sightings) { apply(s -> GameEngine.resolveSubTour(s, sightings)); }
    public void resolveSolarCooker(int score) { apply(s -> GameEngine.resolveSolarCooker(s, score)); }
    public void resolveBlossomFest(int harmony) { apply(s -> GameEngine.resolveBlossomFest(s, harmony)); }
    public void resolveBanjoPlayer(int perfect) { apply(s -> GameEngine.resolveBanjoPlayer(s, perfect)); }

    // Round 131 — interactive minigames
    public void resolveTrapeze(int perfect) { apply(s -> GameEngine.resolveTrapeze(s, perfect)); }
    public void resolveHedgeMaze(int perfect) { apply(s -> GameEngine.resolveHedgeMaze(s, perfect)); }
    public void resolveBeachCleanup(int perfect) { apply(s -> GameEngine.resolveBeachCleanup(s, perfect)); }
    public void resolveCostumeShop(int score) { apply(s -> GameEngine.resolveCostumeShop(s, score)); }
    public void resolveDonutShop(int score) { apply(s -> GameEngine.resolveDonutShop(s, score)); }
    public void resolveLifeguard(int perfect) { apply(s -> GameEngine.resolveLifeguard(s, perfect)); }

    // Round 132 — interactive minigames
    public void resolveSnowGlobe(int score) { apply(s -> GameEngine.resolveSnowGlobe(s, score)); }
    public void resolveStableHand(int perfect) { apply(s -> GameEngine.resolveStableHand(s, perfect)); }
    public void resolvePhoMaster(int matches) { apply(s -> GameEngine.resolvePhoMaster(s, matches)); }
    public void resolveSeaStar(int perfect) { apply(s -> GameEngine.resolveSeaStar(s, perfect)); }
    public void resolveSourdough(int perfect) { apply(s -> GameEngine.resolveSourdough(s, perfect)); }
    public void resolvePizzaMaker(int score) { apply(s -> GameEngine.resolvePizzaMaker(s, score)); }

    // Round 133 — interactive minigames
    public void resolveHurdyGurdy(int perfect) { apply(s -> GameEngine.resolveHurdyGurdy(s, perfect)); }
    public void resolveConcierge(int correct) { apply(s -> GameEngine.resolveConcierge(s, correct)); }
    public void resolveWildlifeCensus(int perfect) { apply(s -> GameEngine.resolveWildlifeCensus(s, perfect)); }
    public void resolveWallpaper(int score) { apply(s -> GameEngine.resolveWallpaper(s, score)); }
    public void resolveEtiquette(int perfect) { apply(s -> GameEngine.resolveEtiquette(s, perfect)); }
    public void resolveBagelSlice(int perfect) { apply(s -> GameEngine.resolveBagelSlice(s, perfect)); }

    // Round 134 — interactive minigames
    public void resolveWaxCylinder(int perfect) { apply(s -> GameEngine.resolveWaxCylinder(s, perfect)); }
    public void resolveCrystalCave(int perfect) { apply(s -> GameEngine.resolveCrystalCave(s, perfect)); }
    public void resolveEmpanada(int score) { apply(s -> GameEngine.resolveEmpanada(s, score)); }
    public void resolveTelescopeWorkshop(int perfect) { apply(s -> GameEngine.resolveTelescopeWorkshop(s, perfect)); }
    public void resolveCabDriver(int correct) { apply(s -> GameEngine.resolveCabDriver(s, correct)); }
    public void resolveTugboat(int perfect) { apply(s -> GameEngine.resolveTugboat(s, perfect)); }

    // Round 135 — interactive minigames
    public void resolveCroissant(int score) { apply(s -> GameEngine.resolveCroissant(s, score)); }
    public void resolveTarot(int perfect) { apply(s -> GameEngine.resolveTarot(s, perfect)); }
    public void resolveMarionette(int perfect) { apply(s -> GameEngine.resolveMarionette(s, perfect)); }
    public void resolveRotiChef(int matches) { apply(s -> GameEngine.resolveRotiChef(s, matches)); }
    public void resolveWindowWasher(int perfect) { apply(s -> GameEngine.resolveWindowWasher(s, perfect)); }
    public void resolveFountainBuilder(int perfect) { apply(s -> GameEngine.resolveFountainBuilder(s, perfect)); }

    // Round 136 — interactive minigames
    public void resolveConductorTest(int perfect) { apply(s -> GameEngine.resolveConductorTest(s, perfect)); }
    public void resolveTatami(int perfect) { apply(s -> GameEngine.resolveTatami(s, perfect)); }
    public void resolveTagine(int matches) { apply(s -> GameEngine.resolveTagine(s, matches)); }
    public void resolveBeachcomber(int perfect) { apply(s -> GameEngine.resolveBeachcomber(s, perfect)); }
    public void resolveRamenBar(int score) { apply(s -> GameEngine.resolveRamenBar(s, score)); }
    public void resolveGelatoStand(int score) { apply(s -> GameEngine.resolveGelatoStand(s, score)); }

    // Round 137 — interactive minigames
    public void resolveLemonade(int perfect) { apply(s -> GameEngine.resolveLemonade(s, perfect)); }
    public void resolveHammerThrow(int perfect) { apply(s -> GameEngine.resolveHammerThrow(s, perfect)); }
    public void resolveMacaron(int score) { apply(s -> GameEngine.resolveMacaron(s, score)); }
    public void resolveGemCutter(int perfect) { apply(s -> GameEngine.resolveGemCutter(s, perfect)); }
    public void resolveEggSpoon(int perfect) { apply(s -> GameEngine.resolveEggSpoon(s, perfect)); }
    public void resolvePloughMatch(int perfect) { apply(s -> GameEngine.resolvePloughMatch(s, perfect)); }

    // Round 138 — interactive minigames
    public void resolveCobbler(int perfect) { apply(s -> GameEngine.resolveCobbler(s, perfect)); }
    public void resolveFalafel(int score) { apply(s -> GameEngine.resolveFalafel(s, score)); }
    public void resolveTomatoHouse(int perfect) { apply(s -> GameEngine.resolveTomatoHouse(s, perfect)); }
    public void resolveHandLoom(int perfect) { apply(s -> GameEngine.resolveHandLoom(s, perfect)); }
    public void resolveVinylMaster(int perfect) { apply(s -> GameEngine.resolveVinylMaster(s, perfect)); }
    public void resolveParkDesign(int score) { apply(s -> GameEngine.resolveParkDesign(s, score)); }

    // Round 139 — interactive minigames
    public void resolvePieFestival(int score) { apply(s -> GameEngine.resolvePieFestival(s, score)); }
    public void resolveBicycleRestore(int perfect) { apply(s -> GameEngine.resolveBicycleRestore(s, perfect)); }
    public void resolveMangoFestival(int score) { apply(s -> GameEngine.resolveMangoFestival(s, score)); }
    public void resolveMarigold(int perfect) { apply(s -> GameEngine.resolveMarigold(s, perfect)); }
    public void resolveTeaHouse(int perfect) { apply(s -> GameEngine.resolveTeaHouse(s, perfect)); }
    public void resolveMovieNight(int score) { apply(s -> GameEngine.resolveMovieNight(s, score)); }

    // Round 140 — interactive minigames
    public void resolveSandalwood(int perfect) { apply(s -> GameEngine.resolveSandalwood(s, perfect)); }
    public void resolveCoconutStand(int score) { apply(s -> GameEngine.resolveCoconutStand(s, score)); }
    public void resolveBanyan(int perfect) { apply(s -> GameEngine.resolveBanyan(s, perfect)); }
    public void resolveSaffron(int matches) { apply(s -> GameEngine.resolveSaffron(s, matches)); }
    public void resolveOliveOil(int perfect) { apply(s -> GameEngine.resolveOliveOil(s, perfect)); }
    public void resolveTopiary(int harmony) { apply(s -> GameEngine.resolveTopiary(s, harmony)); }

    // Round 141 — interactive minigames
    public void resolveSariWeaver(int perfect) { apply(s -> GameEngine.resolveSariWeaver(s, perfect)); }
    public void resolveVegCarving(int perfect) { apply(s -> GameEngine.resolveVegCarving(s, perfect)); }
    public void resolveSugarCane(int perfect) { apply(s -> GameEngine.resolveSugarCane(s, perfect)); }
    public void resolveBlockPrint(int perfect) { apply(s -> GameEngine.resolveBlockPrint(s, perfect)); }
    public void resolveRangoli(int harmony) { apply(s -> GameEngine.resolveRangoli(s, harmony)); }
    public void resolveBambooFlute(int perfect) { apply(s -> GameEngine.resolveBambooFlute(s, perfect)); }

    // Round 142 — interactive minigames
    public void resolveSaltPan(int perfect) { apply(s -> GameEngine.resolveSaltPan(s, perfect)); }
    public void resolvePigmentMixer(int perfect) { apply(s -> GameEngine.resolvePigmentMixer(s, perfect)); }
    public void resolveCoffeePlant(int perfect) { apply(s -> GameEngine.resolveCoffeePlant(s, perfect)); }
    public void resolveSoapMaker(int score) { apply(s -> GameEngine.resolveSoapMaker(s, score)); }
    public void resolveBananaLeaf(int perfect) { apply(s -> GameEngine.resolveBananaLeaf(s, perfect)); }
    public void resolveHenna(int perfect) { apply(s -> GameEngine.resolveHenna(s, perfect)); }

    // Round 143 — interactive minigames
    public void resolveCottonSpin(int perfect) { apply(s -> GameEngine.resolveCottonSpin(s, perfect)); }
    public void resolveTofuMaker(int perfect) { apply(s -> GameEngine.resolveTofuMaker(s, perfect)); }
    public void resolveMangoPickle(int perfect) { apply(s -> GameEngine.resolveMangoPickle(s, perfect)); }
    public void resolveMochiMaker(int perfect) { apply(s -> GameEngine.resolveMochiMaker(s, perfect)); }
    public void resolveGlassBangle(int perfect) { apply(s -> GameEngine.resolveGlassBangle(s, perfect)); }
    public void resolveTinLantern(int perfect) { apply(s -> GameEngine.resolveTinLantern(s, perfect)); }

    // Round 144 — interactive minigames
    public void resolveWagonWheel(int perfect) { apply(s -> GameEngine.resolveWagonWheel(s, perfect)); }
    public void resolveToyBoat(int perfect) { apply(s -> GameEngine.resolveToyBoat(s, perfect)); }
    public void resolveKiteWorkshop(int perfect) { apply(s -> GameEngine.resolveKiteWorkshop(s, perfect)); }
    public void resolveCardamom(int perfect) { apply(s -> GameEngine.resolveCardamom(s, perfect)); }
    public void resolveMosaicTile(int perfect) { apply(s -> GameEngine.resolveMosaicTile(s, perfect)); }
    public void resolvePomegranate(int perfect) { apply(s -> GameEngine.resolvePomegranate(s, perfect)); }

    // Round 145 — interactive minigames
    public void resolveJasmineGarland(int perfect) { apply(s -> GameEngine.resolveJasmineGarland(s, perfect)); }
    public void resolveTablaMaker(int perfect) { apply(s -> GameEngine.resolveTablaMaker(s, perfect)); }
    public void resolveCandleDip(int perfect) { apply(s -> GameEngine.resolveCandleDip(s, perfect)); }
    public void resolveAlmondConf(int perfect) { apply(s -> GameEngine.resolveAlmondConf(s, perfect)); }
    public void resolveWalnutCrack(int perfect) { apply(s -> GameEngine.resolveWalnutCrack(s, perfect)); }
    public void resolveCarrom(int wins) { apply(s -> GameEngine.resolveCarrom(s, wins)); }

    // Round 146 — interactive minigames
    public void resolveToyTrain(int perfect) { apply(s -> GameEngine.resolveToyTrain(s, perfect)); }
    public void resolveGarlicPlait(int perfect) { apply(s -> GameEngine.resolveGarlicPlait(s, perfect)); }
    public void resolveToyBow(int perfect) { apply(s -> GameEngine.resolveToyBow(s, perfect)); }
    public void resolveBhajiStand(int perfect) { apply(s -> GameEngine.resolveBhajiStand(s, perfect)); }
    public void resolveCompassMaker(int perfect) { apply(s -> GameEngine.resolveCompassMaker(s, perfect)); }
    public void resolveIdliStand(int perfect) { apply(s -> GameEngine.resolveIdliStand(s, perfect)); }
    public void resolvePickleJar(int perfect) { apply(s -> GameEngine.resolvePickleJar(s, perfect)); }
    public void resolvePatangKite(int perfect) { apply(s -> GameEngine.resolvePatangKite(s, perfect)); }
    public void resolveBhuttaRoast(int perfect) { apply(s -> GameEngine.resolveBhuttaRoast(s, perfect)); }
    public void resolveDiyaPainter(int perfect) { apply(s -> GameEngine.resolveDiyaPainter(s, perfect)); }
    public void resolveAamrasPress(int perfect) { apply(s -> GameEngine.resolveAamrasPress(s, perfect)); }
    public void resolveKhadiSpin(int perfect) { apply(s -> GameEngine.resolveKhadiSpin(s, perfect)); }
    public void resolveSunflower(int perfect) { apply(s -> GameEngine.resolveSunflower(s, perfect)); }
    public void resolveChaiCart(int perfect) { apply(s -> GameEngine.resolveChaiCart(s, perfect)); }
    public void resolveBonsaiTrim(int perfect) { apply(s -> GameEngine.resolveBonsaiTrim(s, perfect)); }
    public void resolveChestnutRoast(int perfect) { apply(s -> GameEngine.resolveChestnutRoast(s, perfect)); }
    public void resolveSaladBar(int perfect) { apply(s -> GameEngine.resolveSaladBar(s, perfect)); }
    public void resolveTablaTune(int perfect) { apply(s -> GameEngine.resolveTablaTune(s, perfect)); }
    public void resolveHoneyHive(int perfect) { apply(s -> GameEngine.resolveHoneyHive(s, perfect)); }
    public void resolveMintFarm(int perfect) { apply(s -> GameEngine.resolveMintFarm(s, perfect)); }
    public void resolvePretzel(int perfect) { apply(s -> GameEngine.resolvePretzel(s, perfect)); }
    public void resolveVineyard(int perfect) { apply(s -> GameEngine.resolveVineyard(s, perfect)); }
    public void resolveCactusNursery(int perfect) { apply(s -> GameEngine.resolveCactusNursery(s, perfect)); }
    public void resolveTeapotPaint(int perfect) { apply(s -> GameEngine.resolveTeapotPaint(s, perfect)); }
    public void resolveTrafficSignal(int perfect) { apply(s -> GameEngine.resolveTrafficSignal(s, perfect)); }
    public void resolveVolcanoWatch(int perfect) { apply(s -> GameEngine.resolveVolcanoWatch(s, perfect)); }
    public void resolveMuseumCurator(int perfect) { apply(s -> GameEngine.resolveMuseumCurator(s, perfect)); }
    public void resolveFountainRestore(int perfect) { apply(s -> GameEngine.resolveFountainRestore(s, perfect)); }
    public void resolveFerrisWheel(int perfect) { apply(s -> GameEngine.resolveFerrisWheel(s, perfect)); }
    public void resolvePlanetarium(int perfect) { apply(s -> GameEngine.resolvePlanetarium(s, perfect)); }
    public void resolveMetroDispatch(int perfect) { apply(s -> GameEngine.resolveMetroDispatch(s, perfect)); }
    public void resolveFireBrigade(int perfect) { apply(s -> GameEngine.resolveFireBrigade(s, perfect)); }
    public void resolveWeatherBalloon(int perfect) { apply(s -> GameEngine.resolveWeatherBalloon(s, perfect)); }
    public void resolveCraneOp(int perfect) { apply(s -> GameEngine.resolveCraneOp(s, perfect)); }
    public void resolveBikeShare(int perfect) { apply(s -> GameEngine.resolveBikeShare(s, perfect)); }
    public void resolveMountainRescue(int perfect) { apply(s -> GameEngine.resolveMountainRescue(s, perfect)); }
    public void resolveAuroraForecast(int perfect) { apply(s -> GameEngine.resolveAuroraForecast(s, perfect)); }
    public void resolveCanalLock(int perfect) { apply(s -> GameEngine.resolveCanalLock(s, perfect)); }
    public void resolveRadioStation(int perfect) { apply(s -> GameEngine.resolveRadioStation(s, perfect)); }
    public void resolveZooKeeper(int perfect) { apply(s -> GameEngine.resolveZooKeeper(s, perfect)); }
    public void resolveTsunamiSiren(int perfect) { apply(s -> GameEngine.resolveTsunamiSiren(s, perfect)); }
    public void resolveCathedral(int perfect) { apply(s -> GameEngine.resolveCathedral(s, perfect)); }
    public void resolveAirAmbulance(int perfect) { apply(s -> GameEngine.resolveAirAmbulance(s, perfect)); }
    public void resolveTractorMech(int perfect) { apply(s -> GameEngine.resolveTractorMech(s, perfect)); }
    public void resolveMonsoonDrain(int perfect) { apply(s -> GameEngine.resolveMonsoonDrain(s, perfect)); }
    public void resolveSnowPlow(int perfect) { apply(s -> GameEngine.resolveSnowPlow(s, perfect)); }
    public void resolveWindowGlaze(int perfect) { apply(s -> GameEngine.resolveWindowGlaze(s, perfect)); }
    public void resolveOpenMic(int perfect) { apply(s -> GameEngine.resolveOpenMic(s, perfect)); }
    public void resolvePaleoDig(int perfect) { apply(s -> GameEngine.resolvePaleoDig(s, perfect)); }
    public void resolveHarborPilot(int perfect) { apply(s -> GameEngine.resolveHarborPilot(s, perfect)); }
    public void resolvePollinator(int perfect) { apply(s -> GameEngine.resolvePollinator(s, perfect)); }
    public void resolveStationMaster(int perfect) { apply(s -> GameEngine.resolveStationMaster(s, perfect)); }
    public void resolveClimbingWall(int perfect) { apply(s -> GameEngine.resolveClimbingWall(s, perfect)); }
    public void resolveHeritageWall(int perfect) { apply(s -> GameEngine.resolveHeritageWall(s, perfect)); }
    public void resolveTailorShop(int perfect) { apply(s -> GameEngine.resolveTailorShop(s, perfect)); }
    public void resolveCometWatch(int perfect) { apply(s -> GameEngine.resolveCometWatch(s, perfect)); }
    public void resolveCarousel(int perfect) { apply(s -> GameEngine.resolveCarousel(s, perfect)); }
    public void resolveLighthouse(int perfect) { apply(s -> GameEngine.resolveLighthouse(s, perfect)); }
    public void resolveTurtleHatchery(int perfect) { apply(s -> GameEngine.resolveTurtleHatchery(s, perfect)); }
    public void resolveForensics(int perfect) { apply(s -> GameEngine.resolveForensics(s, perfect)); }
    public void resolveAutoRickshaw(int perfect) { apply(s -> GameEngine.resolveAutoRickshaw(s, perfect)); }
    public void resolveBirdRescue(int perfect) { apply(s -> GameEngine.resolveBirdRescue(s, perfect)); }
    public void resolveRefugeeCamp(int perfect) { apply(s -> GameEngine.resolveRefugeeCamp(s, perfect)); }
    public void resolveTempleRestore(int perfect) { apply(s -> GameEngine.resolveTempleRestore(s, perfect)); }
    public void resolveMirrorMaze(int perfect) { apply(s -> GameEngine.resolveMirrorMaze(s, perfect)); }
    public void resolveRiverboat(int perfect) { apply(s -> GameEngine.resolveRiverboat(s, perfect)); }
    public void resolveArchiveVault(int perfect) { apply(s -> GameEngine.resolveArchiveVault(s, perfect)); }
    public void resolveTireShop(int perfect) { apply(s -> GameEngine.resolveTireShop(s, perfect)); }
    public void resolveStormChaser(int perfect) { apply(s -> GameEngine.resolveStormChaser(s, perfect)); }
    public void resolveWindTunnel(int perfect) { apply(s -> GameEngine.resolveWindTunnel(s, perfect)); }
    public void resolveDentalCamp(int perfect) { apply(s -> GameEngine.resolveDentalCamp(s, perfect)); }
    public void resolveRecycling(int perfect) { apply(s -> GameEngine.resolveRecycling(s, perfect)); }
    public void resolvePothole(int perfect) { apply(s -> GameEngine.resolvePothole(s, perfect)); }
    public void resolveOptician(int perfect) { apply(s -> GameEngine.resolveOptician(s, perfect)); }
    public void resolveFilmSet(int perfect) { apply(s -> GameEngine.resolveFilmSet(s, perfect)); }
    public void resolveMountedPolice(int perfect) { apply(s -> GameEngine.resolveMountedPolice(s, perfect)); }
    public void resolveGreenhouse(int perfect) { apply(s -> GameEngine.resolveGreenhouse(s, perfect)); }
    public void resolveVeteransHall(int perfect) { apply(s -> GameEngine.resolveVeteransHall(s, perfect)); }
    public void resolveCensus(int perfect) { apply(s -> GameEngine.resolveCensus(s, perfect)); }
    public void resolveTbm(int perfect) { apply(s -> GameEngine.resolveTbm(s, perfect)); }
    public void resolvePolling(int perfect) { apply(s -> GameEngine.resolvePolling(s, perfect)); }
    public void resolveAirTanker(int perfect) { apply(s -> GameEngine.resolveAirTanker(s, perfect)); }
    public void resolveSafetyAudit(int perfect) { apply(s -> GameEngine.resolveSafetyAudit(s, perfect)); }
    public void resolveTaxiMedallion(int perfect) { apply(s -> GameEngine.resolveTaxiMedallion(s, perfect)); }
    public void resolveRepairCafe(int perfect) { apply(s -> GameEngine.resolveRepairCafe(s, perfect)); }
    public void resolveTramMaint(int perfect) { apply(s -> GameEngine.resolveTramMaint(s, perfect)); }
    public void resolveCoastGuard(int perfect) { apply(s -> GameEngine.resolveCoastGuard(s, perfect)); }
    public void resolvePharmacy(int perfect) { apply(s -> GameEngine.resolvePharmacy(s, perfect)); }
    public void resolveDrawbridge(int perfect) { apply(s -> GameEngine.resolveDrawbridge(s, perfect)); }
    public void resolveKnotSchool(int perfect) { apply(s -> GameEngine.resolveKnotSchool(s, perfect)); }
    public void resolveSkylight(int perfect) { apply(s -> GameEngine.resolveSkylight(s, perfect)); }
    public void resolveRadioTelescope(int perfect) { apply(s -> GameEngine.resolveRadioTelescope(s, perfect)); }
    public void resolveStreetlight(int perfect) { apply(s -> GameEngine.resolveStreetlight(s, perfect)); }
    public void resolveGlassblower(int perfect) { apply(s -> GameEngine.resolveGlassblower(s, perfect)); }
    public void resolveGarbageRoute(int perfect) { apply(s -> GameEngine.resolveGarbageRoute(s, perfect)); }
    public void resolveBikeRace(int perfect) { apply(s -> GameEngine.resolveBikeRace(s, perfect)); }
    public void resolveAirShow(int perfect) { apply(s -> GameEngine.resolveAirShow(s, perfect)); }
    public void resolveMriClinic(int perfect) { apply(s -> GameEngine.resolveMriClinic(s, perfect)); }
    public void resolveFerryTerminal(int perfect) { apply(s -> GameEngine.resolveFerryTerminal(s, perfect)); }
    public void resolveAntique(int perfect) { apply(s -> GameEngine.resolveAntique(s, perfect)); }
    public void resolveQuilting(int perfect) { apply(s -> GameEngine.resolveQuilting(s, perfect)); }
    public void resolveAvalanche(int perfect) { apply(s -> GameEngine.resolveAvalanche(s, perfect)); }
    public void resolveSolarArray(int perfect) { apply(s -> GameEngine.resolveSolarArray(s, perfect)); }
    public void resolveTollPlaza(int perfect) { apply(s -> GameEngine.resolveTollPlaza(s, perfect)); }
    public void resolveMosaic(int perfect) { apply(s -> GameEngine.resolveMosaic(s, perfect)); }
    public void resolveCurtainWall(int perfect) { apply(s -> GameEngine.resolveCurtainWall(s, perfect)); }
    public void resolveDroneShow(int perfect) { apply(s -> GameEngine.resolveDroneShow(s, perfect)); }

    // ===== Internal =====

    private interface Action { ActionResult run(GameState s); }

    private void apply(Action a) {
        GameState s = stateLive.getValue();
        if (s == null) return;
        ActionResult r = a.run(s);
        if (r.error != null) toastLive.setValue(r.error);
        stateLive.setValue(r.state);
        saveRepo.save(r.state);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        bg.shutdown();
    }
}
