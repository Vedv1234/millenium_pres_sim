package com.millenium.presidentsim.ui.screens;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.widget.RadioGroup;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.HolidayType;
import com.millenium.presidentsim.domain.model.HostedWorldEvent;
import com.millenium.presidentsim.domain.model.TariffLevel;
import com.millenium.presidentsim.domain.model.SpaceMilestone;
import com.millenium.presidentsim.domain.model.War;
import com.millenium.presidentsim.domain.model.WorldEventType;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

public class StrategyFragment extends Fragment {

    private GameViewModel vm;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_strategy, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        TextView ideoLine        = v.findViewById(R.id.ideologyLine);
        TextView nuclearStatus   = v.findViewById(R.id.nuclearStatus);
        LinearLayout strikeBtns  = v.findViewById(R.id.strikeButtons);
        TextView weStatus        = v.findViewById(R.id.worldEventStatus);
        LinearLayout weBtns      = v.findViewById(R.id.worldEventButtons);
        Button toggleMedia       = v.findViewById(R.id.btnToggleMedia);
        TextView marketLine      = v.findViewById(R.id.marketLine);

        // Static world-event buttons, one per type
        weBtns.removeAllViews();
        for (WorldEventType t : WorldEventType.values()) {
            Button b = new Button(getContext());
            b.setText("Host " + t.label + " — cost " + Money.format(t.cost)
                    + " / +" + t.approvalBoost + "% approval / " + Money.format(t.tourismRevenue) + " revenue");
            b.setAllCaps(false);
            b.setOnClickListener(view -> vm.hostWorldEvent(t));
            weBtns.addView(b, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        toggleMedia.setOnClickListener(view -> vm.toggleStateMedia());

        // Conscription
        Button btnConscription = v.findViewById(R.id.btnConscription);
        btnConscription.setOnClickListener(view -> vm.toggleConscription());

        // Interest rate
        RadioGroup rateGroup = v.findViewById(R.id.rateGroup);
        rateGroup.setOnCheckedChangeListener((g, id) -> {
            int level = 1;
            if (id == R.id.rateLow) level = 0;
            else if (id == R.id.rateHigh) level = 2;
            vm.setInterestRate(level);
        });

        // Anti-corruption
        v.findViewById(R.id.btnAntiCorruption).setOnClickListener(view -> vm.antiCorruption());

        // Media empire
        TextView mediaLine = v.findViewById(R.id.mediaLine);
        v.findViewById(R.id.btnBuyMedia).setOnClickListener(view -> vm.buyMediaOutlet());

        // National holidays
        LinearLayout holidayBtns = v.findViewById(R.id.holidayButtons);
        for (HolidayType ht : HolidayType.values()) {
            Button hb = new Button(getContext());
            hb.setText("Declare: " + ht.label + " — $1M (+5 approval)");
            hb.setAllCaps(false);
            hb.setTag(ht);
            hb.setOnClickListener(view -> vm.declareHoliday(ht));
            holidayBtns.addView(hb, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // Debt restructuring
        Button btnRestructure = v.findViewById(R.id.btnRestructure);
        btnRestructure.setOnClickListener(view -> vm.restructureDebt());

        // Sovereign Fund
        TextView fundLine = v.findViewById(R.id.fundLine);
        v.findViewById(R.id.btnDeposit).setOnClickListener(view -> vm.depositFund(10_000_000L));
        v.findViewById(R.id.btnWithdraw).setOnClickListener(view -> vm.withdrawFund(10_000_000L));

        // Radio
        Button btnRadio = v.findViewById(R.id.btnRadio);
        btnRadio.setOnClickListener(view -> vm.buildRadio());

        // Reshuffle
        Button btnReshuffle = v.findViewById(R.id.btnReshuffle);
        btnReshuffle.setOnClickListener(view -> vm.cabinetReshuffle());

        // Poll display
        TextView pollLine = v.findViewById(R.id.pollLine);

        // Space race buttons (static for all milestones)
        LinearLayout spaceBtns = v.findViewById(R.id.spaceButtons);
        TextView spaceStatus = v.findViewById(R.id.spaceStatus);
        for (SpaceMilestone m : SpaceMilestone.values()) {
            Button b = new Button(getContext());
            b.setText("Launch: " + m.label + " — " + Money.format(m.cost) + " / " + m.monthsToComplete + "mo");
            b.setAllCaps(false);
            b.setOnClickListener(view -> vm.launchSpace(m));
            spaceBtns.addView(b, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        v.findViewById(R.id.btnMissionControl).setOnClickListener(view -> showMissionControl());

        // Emergency
        TextView emergencyLine = v.findViewById(R.id.emergencyLine);
        Button btnEmergency = v.findViewById(R.id.btnEmergency);
        btnEmergency.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().emergencyActive)
                vm.endEmergency();
            else vm.declareEmergency();
        });

        // Tariffs
        RadioGroup tariffGroup = v.findViewById(R.id.tariffGroup);
        tariffGroup.setOnCheckedChangeListener((g, id) -> {
            TariffLevel level = TariffLevel.FREE_TRADE;
            if (id == R.id.tariffLow) level = TariffLevel.LOW;
            else if (id == R.id.tariffMed) level = TariffLevel.MEDIUM;
            else if (id == R.id.tariffHigh) level = TariffLevel.HIGH;
            vm.setTariff(level);
        });

        // Surveillance
        Button btnSurveillance = v.findViewById(R.id.btnSurveillance);
        btnSurveillance.setOnClickListener(view -> vm.toggleSurveillance());

        // Parade
        Button btnParade = v.findViewById(R.id.btnParade);
        btnParade.setOnClickListener(view -> vm.hostParade());

        // Energy line
        TextView energyLine = v.findViewById(R.id.energyLine);

        // Print money
        Button btnPrint = v.findViewById(R.id.btnPrint);
        btnPrint.setOnClickListener(view -> vm.printMoney());

        // Think tanks
        TextView thinkLine = v.findViewById(R.id.thinkLine);
        Button btnThinkTank = v.findViewById(R.id.btnThinkTank);
        btnThinkTank.setOnClickListener(view -> vm.fundThinkTank());

        // Anti-piracy
        TextView piracyLine = v.findViewById(R.id.piracyLine);
        Button btnAntiPiracy = v.findViewById(R.id.btnAntiPiracy);
        btnAntiPiracy.setOnClickListener(view -> vm.deployAntiPiracy());

        // Museum
        Button btnMuseum = v.findViewById(R.id.btnMuseum);
        btnMuseum.setOnClickListener(view -> vm.buildMuseum());

        // Black Ops
        RadioGroup blackOpsGroup = v.findViewById(R.id.blackOpsGroup);
        blackOpsGroup.setOnCheckedChangeListener((g, id) -> {
            int level = 0;
            if (id == R.id.bo1) level = 1;
            else if (id == R.id.bo3) level = 3;
            else if (id == R.id.bo5) level = 5;
            vm.setBlackOps(level);
        });

        // Brain Gain
        Button btnBrainGain = v.findViewById(R.id.btnBrainGain);
        btnBrainGain.setOnClickListener(view -> vm.startBrainGain());

        // Lottery
        TextView lotteryLine = v.findViewById(R.id.lotteryLine);
        Button btnLottery = v.findViewById(R.id.btnLottery);
        btnLottery.setOnClickListener(view -> vm.toggleLottery());
        Button btnSuperDraw = v.findViewById(R.id.btnSuperDraw);
        btnSuperDraw.setOnClickListener(view -> vm.superLotteryDraw());

        // Tourism Campaign
        TextView tourismCampaignLine = v.findViewById(R.id.tourismCampaignLine);
        Button btnTourismCampaign = v.findViewById(R.id.btnTourismCampaign);
        btnTourismCampaign.setOnClickListener(view -> vm.launchTourismCampaign());

        // Water Crisis
        TextView waterLine = v.findViewById(R.id.waterLine);
        Button btnDesalination = v.findViewById(R.id.btnDesalination);
        btnDesalination.setOnClickListener(view -> vm.buildDesalinationPlant());

        // National Guard
        TextView guardLine = v.findViewById(R.id.guardLine);
        Button btnGuard = v.findViewById(R.id.btnGuard);
        btnGuard.setOnClickListener(view -> vm.toggleNationalGuard());

        // Media Censorship
        TextView censorLine = v.findViewById(R.id.censorLine);
        Button btnCensor = v.findViewById(R.id.btnCensor);
        btnCensor.setOnClickListener(view -> vm.toggleMediaCensorship());

        // National Airline
        TextView airlineLine = v.findViewById(R.id.airlineLine);
        Button btnAirline = v.findViewById(R.id.btnAirline);
        btnAirline.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().nationalAirlineActive) {
                vm.privatizeAirline();
            } else {
                vm.establishNationalAirline();
            }
        });

        // Arms Limitation
        TextView armsLimitLine = v.findViewById(R.id.armsLimitLine);
        Button btnArmsLimit = v.findViewById(R.id.btnArmsLimit);
        btnArmsLimit.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().armsLimitationSigned) {
                vm.breakArmsLimitation();
            } else {
                vm.signArmsLimitation();
            }
        });

        // Population Policy
        TextView popPolicyLine = v.findViewById(R.id.popPolicyLine);
        RadioGroup popPolicyGroup = v.findViewById(R.id.popPolicyGroup);
        popPolicyGroup.setOnCheckedChangeListener((g, id) -> {
            com.millenium.presidentsim.domain.model.PopulationPolicy pol;
            if (id == R.id.popProNatal) pol = com.millenium.presidentsim.domain.model.PopulationPolicy.PRO_NATALIST;
            else if (id == R.id.popOneChild) pol = com.millenium.presidentsim.domain.model.PopulationPolicy.ONE_CHILD;
            else pol = com.millenium.presidentsim.domain.model.PopulationPolicy.NEUTRAL;
            vm.setPopulationPolicy(pol);
        });

        // Cyber Defense
        TextView cyberDefLine = v.findViewById(R.id.cyberDefLine);
        Button btnCyberDef = v.findViewById(R.id.btnCyberDef);
        btnCyberDef.setOnClickListener(view -> vm.upgradeCyberDefense());

        // Heritage Sites
        TextView heritageLine = v.findViewById(R.id.heritageLine);
        Button btnHeritage = v.findViewById(R.id.btnHeritage);
        btnHeritage.setOnClickListener(view -> vm.designateHeritageSite());

        // Public Transit
        TextView transitLine = v.findViewById(R.id.transitLine);
        Button btnTransit = v.findViewById(R.id.btnTransit);
        btnTransit.setOnClickListener(view -> vm.upgradeTransit());

        // State Religion
        TextView religionLine = v.findViewById(R.id.religionLine);
        RadioGroup religionGroup = v.findViewById(R.id.religionGroup);
        religionGroup.setOnCheckedChangeListener((g, id) -> {
            com.millenium.presidentsim.domain.model.StateReligion rel;
            if (id == R.id.relOfficial) rel = com.millenium.presidentsim.domain.model.StateReligion.OFFICIAL;
            else if (id == R.id.relSecular) rel = com.millenium.presidentsim.domain.model.StateReligion.SECULAR;
            else rel = com.millenium.presidentsim.domain.model.StateReligion.NONE;
            vm.setStateReligion(rel);
        });

        // Foreign Students
        TextView studentsLine = v.findViewById(R.id.studentsLine);
        Button btnStudents = v.findViewById(R.id.btnStudents);
        btnStudents.setOnClickListener(view -> vm.toggleForeignStudents());

        // Border Wall
        TextView wallLine = v.findViewById(R.id.wallLine);
        Button btnWall = v.findViewById(R.id.btnWall);
        btnWall.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().borderWallBuilt) {
                vm.demolishBorderWall();
            } else {
                vm.buildBorderWall();
            }
        });

        // Sports League
        TextView sportsLine = v.findViewById(R.id.sportsLine);
        Button btnSports = v.findViewById(R.id.btnSports);
        btnSports.setOnClickListener(view -> vm.toggleSportsLeague());
        Button btnChampionship = v.findViewById(R.id.btnChampionship);
        btnChampionship.setOnClickListener(view -> vm.hostInternationalChampionship());

        // Pandemic Prep
        TextView pandemicLine = v.findViewById(R.id.pandemicLine);
        Button btnPandemic = v.findViewById(R.id.btnPandemic);
        btnPandemic.setOnClickListener(view -> vm.upgradePandemicPrep());

        // Currency Peg
        TextView pegLine = v.findViewById(R.id.pegLine);
        Button btnPeg = v.findViewById(R.id.btnPeg);
        btnPeg.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().currencyPegTargetId != null) {
                vm.breakCurrencyPeg();
            } else {
                // Peg to strongest friendly nation
                com.millenium.presidentsim.domain.model.GameState st = vm.state().getValue();
                if (st == null) return;
                String bestId = null; long bestGdp = 0;
                for (com.millenium.presidentsim.domain.model.CountryState cs : st.countries.values()) {
                    if (cs.country.id.equals(st.playerCountryId)) continue;
                    if (st.relations.get(st.playerCountryId, cs.country.id) > 20 && cs.gdp > bestGdp) {
                        bestGdp = cs.gdp; bestId = cs.country.id;
                    }
                }
                if (bestId != null) vm.pegCurrency(bestId);
            }
        });

        // Whistleblower
        TextView whistleLine = v.findViewById(R.id.whistleLine);
        Button btnWhistle = v.findViewById(R.id.btnWhistle);
        btnWhistle.setOnClickListener(view -> vm.toggleWhistleblower());

        // Foreign Base
        TextView baseLine = v.findViewById(R.id.baseLine);
        Button btnBase = v.findViewById(R.id.btnBase);
        btnBase.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().foreignBaseActive) vm.evictForeignBase();
            else vm.inviteForeignBase();
        });

        // Pension Fund
        TextView pensionLine = v.findViewById(R.id.pensionLine);
        Button btnPension = v.findViewById(R.id.btnPension);
        btnPension.setOnClickListener(view -> vm.togglePensionFund());

        // Space Tourism
        TextView spaceTourLine = v.findViewById(R.id.spaceTourLine);
        Button btnSpaceTour = v.findViewById(R.id.btnSpaceTour);
        btnSpaceTour.setOnClickListener(view -> vm.toggleSpaceTourism());

        // Digital Currency
        TextView digitalLine = v.findViewById(R.id.digitalLine);
        Button btnDigital = v.findViewById(R.id.btnDigital);
        btnDigital.setOnClickListener(view -> vm.toggleDigitalCurrency());

        // Free Trade Zone
        TextView ftzLine = v.findViewById(R.id.ftzLine);
        Button btnFTZ = v.findViewById(R.id.btnFTZ);
        btnFTZ.setOnClickListener(view -> vm.toggleFreeTradeZone());

        // Climate Engineering
        TextView climateEngLine = v.findViewById(R.id.climateEngLine);
        Button btnClimateEng = v.findViewById(R.id.btnClimateEng);
        btnClimateEng.setOnClickListener(view -> vm.activateClimateEngineering());

        // Public Housing
        TextView housingLine = v.findViewById(R.id.housingLine);
        Button btnHousing = v.findViewById(R.id.btnHousing);
        btnHousing.setOnClickListener(view -> vm.upgradePublicHousing());

        // War Bonds
        TextView warBondLine = v.findViewById(R.id.warBondLine);
        Button btnWarBond = v.findViewById(R.id.btnWarBond);
        btnWarBond.setOnClickListener(view -> vm.issueWarBonds());

        // Mercenaries
        TextView mercLine = v.findViewById(R.id.mercLine);
        Button btnMerc = v.findViewById(R.id.btnMerc);
        btnMerc.setOnClickListener(view -> vm.hireMercenaries());

        // Bunker
        TextView bunkerLine = v.findViewById(R.id.bunkerLine);
        Button btnBunker = v.findViewById(R.id.btnBunker);
        btnBunker.setOnClickListener(view -> vm.buildBunker());

        // Veterans
        TextView vetLine = v.findViewById(R.id.vetLine);
        Button btnVet = v.findViewById(R.id.btnVet);
        btnVet.setOnClickListener(view -> vm.toggleVeteransFunding());

        // Reserve Corps
        TextView reserveLine = v.findViewById(R.id.reserveLine);
        Button btnReserve = v.findViewById(R.id.btnReserve);
        btnReserve.setOnClickListener(view -> vm.buildReserveCorps());

        // Debt-Nature
        TextView debtNatureLine = v.findViewById(R.id.debtNatureLine);
        Button btnDebtNature = v.findViewById(R.id.btnDebtNature);
        btnDebtNature.setOnClickListener(view -> vm.debtNatureSwap());

        // Succession
        TextView successorLine = v.findViewById(R.id.successorLine);
        LinearLayout successorButtons = v.findViewById(R.id.successorButtons);
        for (com.millenium.presidentsim.domain.model.SuccessorType st : com.millenium.presidentsim.domain.model.SuccessorType.values()) {
            Button sb = new Button(getContext());
            sb.setText(st.label);
            sb.setAllCaps(false);
            sb.setTag(st);
            sb.setOnClickListener(view -> vm.appointSuccessor(st));
            successorButtons.addView(sb, new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // Resource Stockpile
        TextView stockpileLine = v.findViewById(R.id.stockpileLine);
        v.findViewById(R.id.btnBuyOil).setOnClickListener(view -> vm.buyStockpile("OIL"));
        v.findViewById(R.id.btnSellOil).setOnClickListener(view -> vm.sellStockpile("OIL"));
        v.findViewById(R.id.btnBuyGold).setOnClickListener(view -> vm.buyStockpile("GOLD"));
        v.findViewById(R.id.btnSellGold).setOnClickListener(view -> vm.sellStockpile("GOLD"));

        // Maintenance Fund
        TextView maintLine = v.findViewById(R.id.maintLine);
        Button btnMaint = v.findViewById(R.id.btnMaint);
        btnMaint.setOnClickListener(view -> vm.toggleMaintenanceFund());

        // Cyber Insurance
        TextView cyberInsLine = v.findViewById(R.id.cyberInsLine);
        Button btnCyberIns = v.findViewById(R.id.btnCyberIns);
        btnCyberIns.setOnClickListener(view -> vm.toggleCyberInsurance());

        // Crypto Mining
        TextView cryptoLine = v.findViewById(R.id.cryptoLine);
        Button btnCrypto = v.findViewById(R.id.btnCrypto);
        btnCrypto.setOnClickListener(view -> vm.toggleCryptoMining());

        // Crisis Hotline
        TextView hotlineLine = v.findViewById(R.id.hotlineLine);
        Button btnHotline = v.findViewById(R.id.btnHotline);
        btnHotline.setOnClickListener(view -> vm.activateCrisisHotline());

        // Festival
        TextView festivalLine = v.findViewById(R.id.festivalLine);
        Button btnFestival = v.findViewById(R.id.btnFestival);
        btnFestival.setOnClickListener(view -> vm.holdFestival());

        // Citizen Protection
        TextView citizenProtLine = v.findViewById(R.id.citizenProtLine);
        Button btnCitizenProt = v.findViewById(R.id.btnCitizenProt);
        btnCitizenProt.setOnClickListener(view -> vm.toggleCitizenProtection());

        // Cabinet Meeting
        TextView cabinetMeetLine = v.findViewById(R.id.cabinetMeetLine);
        Button btnCabEcon = v.findViewById(R.id.btnCabEcon);
        Button btnCabMil = v.findViewById(R.id.btnCabMil);
        Button btnCabAppr = v.findViewById(R.id.btnCabAppr);
        btnCabEcon.setOnClickListener(view -> vm.emergencyCabinetMeeting(0));
        btnCabMil.setOnClickListener(view -> vm.emergencyCabinetMeeting(1));
        btnCabAppr.setOnClickListener(view -> vm.emergencyCabinetMeeting(2));

        // Propaganda Blitz
        TextView blitzLine = v.findViewById(R.id.blitzLine);
        Button btnBlitz = v.findViewById(R.id.btnBlitz);
        btnBlitz.setOnClickListener(view -> vm.launchPropagandaBlitz());

        // Legacy Speech
        TextView speechLine = v.findViewById(R.id.speechLine);
        Button btnSpeech = v.findViewById(R.id.btnSpeech);
        btnSpeech.setOnClickListener(view -> vm.giveLegacySpeech());

        // Counter-Propaganda
        TextView propCounterLine = v.findViewById(R.id.propCounterLine);
        Button btnPropCounter = v.findViewById(R.id.btnPropCounter);
        btnPropCounter.setOnClickListener(view -> vm.propagandaCounter());

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            ideoLine.setText("Ideology: " + state.ideology.label + "  •  " + state.ideology.description);

            // Nuclear status
            boolean hasTech = state.player().researched.contains("nuclear");
            nuclearStatus.setText("Tech: " + (hasTech ? "Researched" : "Not researched")
                    + "  •  Warheads: " + state.nukes
                    + (state.nuclearStrikeUsedThisGame ? "  •  Strike spent" : ""));

            strikeBtns.removeAllViews();
            if (hasTech && state.nukes > 0 && !state.nuclearStrikeUsedThisGame && !state.wars.isEmpty()) {
                for (War w : state.wars) {
                    Button b = new Button(getContext());
                    String tname = state.countries.get(w.opponentId) != null
                            ? state.countries.get(w.opponentId).country.name : w.opponentId;
                    b.setText("Strike " + tname);
                    b.setAllCaps(false);
                    b.setOnClickListener(view -> vm.nuclearStrike(w.opponentId));
                    strikeBtns.addView(b);
                }
            } else if (hasTech && state.wars.isEmpty()) {
                TextView t = new TextView(getContext());
                t.setText("(must be at war with a country to strike)");
                t.setTextColor(0xB3FFFFFF);
                strikeBtns.addView(t);
            } else if (!hasTech) {
                TextView t = new TextView(getContext());
                t.setText("Research the 'Nuclear Technology' tech first, then build Nuclear Silos.");
                t.setTextColor(0xB3FFFFFF);
                strikeBtns.addView(t);
            }

            // World event cooldown
            int cooldownLeft = 0;
            HostedWorldEvent last = null;
            for (HostedWorldEvent h : state.hostedWorldEvents) {
                if (last == null || h.monthHosted > last.monthHosted) last = h;
            }
            if (last != null) cooldownLeft = Math.max(0, 60 - (state.month - last.monthHosted));
            weStatus.setText(last == null
                    ? "Hosted: never"
                    : "Last hosted: " + last.type.label + " (cooldown " + cooldownLeft + "mo left)");
            for (int i = 0; i < weBtns.getChildCount(); i++) {
                weBtns.getChildAt(i).setEnabled(cooldownLeft == 0);
            }

            toggleMedia.setText(state.stateMediaOn ? "Shut Down State Media" : "Activate State Media");

            marketLine.setText("Index: " + state.marketIndex
                    + " (started at 1000)  •  Media: " + (state.stateMediaOn ? "ON" : "off"));

            // Conscription button label
            btnConscription.setText(state.conscriptionActive ? "End Conscription" : "Activate Conscription");

            // Interest rate — match radio to state without triggering listener
            rateGroup.setOnCheckedChangeListener(null);
            if (state.interestRatePolicy == 0) rateGroup.check(R.id.rateLow);
            else if (state.interestRatePolicy == 2) rateGroup.check(R.id.rateHigh);
            else rateGroup.check(R.id.rateNormal);
            rateGroup.setOnCheckedChangeListener((g, id) -> {
                int lev = 1;
                if (id == R.id.rateLow) lev = 0;
                else if (id == R.id.rateHigh) lev = 2;
                vm.setInterestRate(lev);
            });

            // Space status
            StringBuilder sp = new StringBuilder("Completed: ");
            if (state.spaceMilestonesCompleted.isEmpty()) sp.append("(none)");
            else sp.append(String.join(", ", state.spaceMilestonesCompleted));
            if (state.activeSpaceMission != null) {
                int left = state.activeSpaceMission.finishOnMonth - state.month;
                sp.append("\nIn progress: ").append(state.activeSpaceMission.milestone.label)
                  .append(" (").append(left).append("mo left)");
            }
            spaceStatus.setText(sp.toString());
            // Disable launch buttons if mission active
            for (int i = 0; i < spaceBtns.getChildCount(); i++) {
                spaceBtns.getChildAt(i).setEnabled(state.activeSpaceMission == null);
            }

            // Media
            mediaLine.setText("Outlets: " + state.mediaOutlets + " / 6"
                    + "  •  Media Power: " + state.mediaPower + "/100"
                    + "  •  Upkeep: " + Money.format((long) state.mediaOutlets * 50_000) + "/mo");

            // Holidays — disable declared
            for (int i = 0; i < holidayBtns.getChildCount(); i++) {
                View child = holidayBtns.getChildAt(i);
                HolidayType ht = (HolidayType) child.getTag();
                child.setEnabled(ht != null && !state.holidays.contains(ht.name()) && state.holidays.size() < 2);
            }

            // Restructure
            boolean canRestructure = state.creditRating.ordinal() >= com.millenium.presidentsim.domain.model.CreditRating.BB.ordinal()
                    && !state.loans.isEmpty() && (state.month - state.lastRestructureMonth >= 48);
            btnRestructure.setEnabled(canRestructure);

            // Fund
            fundLine.setText("Balance: " + Money.format(state.sovereignFund.balance)
                    + "  •  Growth linked to market index (" + state.marketIndex + ")");

            // Radio
            btnRadio.setEnabled(!state.propagandaRadioBuilt);
            btnRadio.setText(state.propagandaRadioBuilt ? "Radio Active" : "Build Radio Network ($3M)");

            // Reshuffle
            boolean canReshuffle = state.month - state.lastReshuffleMonth >= 48;
            btnReshuffle.setEnabled(canReshuffle);

            // Poll
            if (!state.polls.isEmpty()) {
                com.millenium.presidentsim.domain.model.OpinionPoll latest =
                        state.polls.get(state.polls.size() - 1);
                pollLine.setText("Month " + latest.month + ": " + latest.weakestFaction
                        + " most unhappy — \"" + latest.demand + "\"");
            } else {
                pollLine.setText("(first poll at month 6)");
            }

            // Emergency
            emergencyLine.setText(state.emergencyActive
                    ? "ACTIVE (month " + (state.month - state.emergencyStartMonth) + "/12) — build -50%, elec suspended"
                    : "Available — suspends elections, halves build costs, but -5 approval/mo.");
            btnEmergency.setText(state.emergencyActive ? "End Emergency" : "Declare Emergency");

            // Tariffs (sync radio without triggering listener)
            tariffGroup.setOnCheckedChangeListener(null);
            switch (state.tariffLevel) {
                case FREE_TRADE: tariffGroup.check(R.id.tariffFree); break;
                case LOW:        tariffGroup.check(R.id.tariffLow); break;
                case MEDIUM:     tariffGroup.check(R.id.tariffMed); break;
                case HIGH:       tariffGroup.check(R.id.tariffHigh); break;
            }
            tariffGroup.setOnCheckedChangeListener((g2, id2) -> {
                TariffLevel lev = TariffLevel.FREE_TRADE;
                if (id2 == R.id.tariffLow) lev = TariffLevel.LOW;
                else if (id2 == R.id.tariffMed) lev = TariffLevel.MEDIUM;
                else if (id2 == R.id.tariffHigh) lev = TariffLevel.HIGH;
                vm.setTariff(lev);
            });

            // Surveillance
            btnSurveillance.setText(state.surveillanceActive ? "Shut Down Surveillance" : "Activate Surveillance");

            // Parade
            boolean canParade = state.month - state.lastParadeMonth >= 12;
            btnParade.setEnabled(canParade);

            // Energy
            energyLine.setText("Index: " + state.energyIndex + " / 100"
                    + (state.energyIndex > 70 ? " — energy independent (resilient to shocks)" : ""));

            // Print money cooldown
            boolean canPrint = state.month - state.lastPrintMonth >= 6;
            btnPrint.setEnabled(canPrint);

            // Think tanks
            thinkLine.setText("Active: " + state.thinkTankCount + " / 3 (each -10% research time, stacking)");
            btnThinkTank.setEnabled(state.thinkTankCount < 3);

            // Piracy
            piracyLine.setText("Piracy: " + (state.piracyActive ? "ACTIVE (stealing route income)" : "none")
                    + "  •  Patrol: " + (state.antiPiracyDeployed ? "deployed" : "not deployed"));
            btnAntiPiracy.setEnabled(!state.antiPiracyDeployed);

            // Museum / Black ops / Brain gain
            btnMuseum.setEnabled(!state.museumBuilt);
            int blackOpsId = state.blackOpsBudget == 0 ? R.id.bo0
                    : state.blackOpsBudget == 1 ? R.id.bo1
                    : state.blackOpsBudget <= 3 ? R.id.bo3 : R.id.bo5;
            if (blackOpsGroup.getCheckedRadioButtonId() != blackOpsId) {
                blackOpsGroup.setOnCheckedChangeListener(null);
                blackOpsGroup.check(blackOpsId);
                blackOpsGroup.setOnCheckedChangeListener((g, id) -> {
                    int lvl = id == R.id.bo1 ? 1 : id == R.id.bo3 ? 3 : id == R.id.bo5 ? 5 : 0;
                    vm.setBlackOps(lvl);
                });
            }
            btnBrainGain.setEnabled(!state.brainGainActive);

            // Lottery
            if (state.lotteryActive) {
                lotteryLine.setText("ACTIVE — earning " + Money.format(state.lotteryMonthlyIncome) + "/mo. Corruption +1/mo.");
                btnLottery.setText("Shut Down Lottery");
                btnSuperDraw.setVisibility(android.view.View.VISIBLE);
                boolean drawReady = state.month - state.lastSuperDrawMonth >= 6;
                btnSuperDraw.setEnabled(drawReady);
                btnSuperDraw.setText(drawReady ? "Super Draw ($2M → $5M)" : "Draw CD");
            } else {
                lotteryLine.setText("Not active. Launch for $2M setup, earns ~$500K+/mo.");
                btnLottery.setText("Launch Lottery ($2M)");
                btnSuperDraw.setVisibility(android.view.View.GONE);
            }

            // Tourism Campaign
            if (state.tourismCampaignActive) {
                tourismCampaignLine.setText("ACTIVE — +50% tourism revenue. " + (state.tourismCampaignEndMonth - state.month) + " months left.");
                btnTourismCampaign.setEnabled(false);
            } else {
                tourismCampaignLine.setText("No active campaign. Launch to boost tourism by 50% for 12 months.");
                btnTourismCampaign.setEnabled(true);
            }

            // Water
            waterLine.setText("Scarcity: " + state.waterScarcity + "/100"
                    + "  •  Desalination plants: " + state.desalinationPlants + "/5"
                    + (state.waterScarcity > 60 ? "  •  CRISIS — food & approval falling!" : ""));
            btnDesalination.setEnabled(state.desalinationPlants < 5);

            // National Guard
            guardLine.setText(state.nationalGuardActive
                    ? "ACTIVE — rebellion suppression x2, +2 coup tolerance. Upkeep $500K/mo."
                    : "Not active. Domestic militia for rebellion/coup defense.");
            btnGuard.setText(state.nationalGuardActive ? "Disband Guard" : "Establish Guard ($3M)");

            // Media Censorship
            censorLine.setText(state.mediaCensorshipActive
                    ? "ACTIVE — scandal damage halved. Civil liberties -3/mo. International criticism."
                    : "Not active. Toggle to halve negative event approval damage.");
            btnCensor.setText(state.mediaCensorshipActive ? "Lift Censorship" : "Enact Censorship");

            // National Airline
            if (state.nationalAirlineActive) {
                airlineLine.setText("ACTIVE — Revenue: " + Money.format(state.airlineRevenue) + "/mo"
                        + "  •  Routes: " + state.airlineRoutes);
                btnAirline.setText("Privatize ($15M lump sum)");
            } else {
                airlineLine.setText("No state airline. Establish for $10M — revenue scales with routes & relations.");
                btnAirline.setText("Establish Airline ($10M)");
            }

            // Arms Limitation
            if (state.armsLimitationSigned) {
                armsLimitLine.setText("SIGNED — " + state.armsLimitationMembers.size() + " members."
                        + " Military capped at " + state.armsLimitationMilitaryCap + ". Saving $1M/mo.");
                btnArmsLimit.setText("Break Treaty (relations penalty)");
            } else {
                armsLimitLine.setText("Not signed. Cap military to save $1M/mo upkeep.");
                btnArmsLimit.setText("Sign Arms Limitation");
            }

            // Population Policy
            popPolicyLine.setText("Current: " + state.populationPolicy.label
                    + "  •  Pop: " + (state.playerPopulation / 1_000_000) + "M");
            int popId = state.populationPolicy == com.millenium.presidentsim.domain.model.PopulationPolicy.PRO_NATALIST ? R.id.popProNatal
                    : state.populationPolicy == com.millenium.presidentsim.domain.model.PopulationPolicy.ONE_CHILD ? R.id.popOneChild
                    : R.id.popNeutral;
            if (popPolicyGroup.getCheckedRadioButtonId() != popId) {
                popPolicyGroup.setOnCheckedChangeListener(null);
                popPolicyGroup.check(popId);
                popPolicyGroup.setOnCheckedChangeListener((g, id) -> {
                    com.millenium.presidentsim.domain.model.PopulationPolicy pol;
                    if (id == R.id.popProNatal) pol = com.millenium.presidentsim.domain.model.PopulationPolicy.PRO_NATALIST;
                    else if (id == R.id.popOneChild) pol = com.millenium.presidentsim.domain.model.PopulationPolicy.ONE_CHILD;
                    else pol = com.millenium.presidentsim.domain.model.PopulationPolicy.NEUTRAL;
                    vm.setPopulationPolicy(pol);
                });
            }

            // Cyber Defense
            long cyberCost = (state.cyberDefenseLevel + 1) * 5L;
            cyberDefLine.setText("Level: " + state.cyberDefenseLevel + " / 3"
                    + "  •  Block chance: " + (state.cyberDefenseLevel * 25) + "%"
                    + (state.cyberDefenseLevel >= 2 ? "  •  Counter-intel active" : ""));
            btnCyberDef.setEnabled(state.cyberDefenseLevel < 3);
            btnCyberDef.setText(state.cyberDefenseLevel >= 3 ? "Max Level" : "Upgrade ($" + cyberCost + "M)");

            // Heritage Sites
            heritageLine.setText("Sites: " + state.heritageSiteCount + " / 3"
                    + "  •  Each: +5 cultural influence, +tourism");
            btnHeritage.setEnabled(state.heritageSiteCount < 3);

            // Public Transit
            transitLine.setText("Level: " + state.transitLevel + " / 3"
                    + (state.transitLevel > 0 ? "  •  Pollution -" + (state.transitLevel * 3) + "/mo, GDP +" + (state.transitLevel * 200) + "K/mo" : ""));
            btnTransit.setEnabled(state.transitLevel < 3);
            btnTransit.setText(state.transitLevel >= 3 ? "Max Level" : "Upgrade Transit ($5M)");

            // State Religion
            religionLine.setText("Current: " + state.stateReligion.label + "  •  " + state.stateReligion.description);
            int relId = state.stateReligion == com.millenium.presidentsim.domain.model.StateReligion.OFFICIAL ? R.id.relOfficial
                    : state.stateReligion == com.millenium.presidentsim.domain.model.StateReligion.SECULAR ? R.id.relSecular
                    : R.id.relNone;
            if (religionGroup.getCheckedRadioButtonId() != relId) {
                religionGroup.setOnCheckedChangeListener(null);
                religionGroup.check(relId);
                religionGroup.setOnCheckedChangeListener((g, id) -> {
                    com.millenium.presidentsim.domain.model.StateReligion rel;
                    if (id == R.id.relOfficial) rel = com.millenium.presidentsim.domain.model.StateReligion.OFFICIAL;
                    else if (id == R.id.relSecular) rel = com.millenium.presidentsim.domain.model.StateReligion.SECULAR;
                    else rel = com.millenium.presidentsim.domain.model.StateReligion.NONE;
                    vm.setStateReligion(rel);
                });
            }

            // Foreign Students
            if (state.foreignStudentsActive) {
                studentsLine.setText("ACTIVE — Tuition: " + Money.format(state.studentTuitionIncome) + "/mo. Upkeep $1M/mo. +relations annually.");
                btnStudents.setText("End Program");
            } else {
                studentsLine.setText("Not active. Requires education >= 50 (current: " + state.educationIndex + ").");
                btnStudents.setText("Launch Program");
                btnStudents.setEnabled(state.educationIndex >= 50);
            }

            // Border Wall
            if (state.borderWallBuilt) {
                wallLine.setText("BUILT — Refugee upkeep halved, rebellion slowed. Upkeep $500K/mo.");
                btnWall.setText("Demolish Wall (+relations)");
            } else {
                wallLine.setText("No wall. Build to halve refugee costs and slow rebellions. Damages all relations.");
                btnWall.setText("Build Wall ($6M)");
            }

            // Sports League
            if (state.sportsLeagueActive) {
                sportsLine.setText("ACTIVE — +1 approval/mo. Annual championship in month 6.");
                btnSports.setText("Disband League");
                btnChampionship.setVisibility(android.view.View.VISIBLE);
                btnChampionship.setEnabled(state.month - state.lastChampionshipMonth >= 12);
            } else {
                sportsLine.setText("No league. Establish for +approval, annual tournaments, cultural influence.");
                btnSports.setText("Establish League ($4M)");
                btnChampionship.setVisibility(android.view.View.GONE);
            }

            // Pandemic Prep
            pandemicLine.setText("Level: " + state.pandemicPrepLevel + " / 3"
                    + "  •  Pandemic damage reduced by " + (state.pandemicPrepLevel * 33) + "%"
                    + "  •  Healthcare: " + state.healthcareRating + "/100");
            btnPandemic.setEnabled(state.pandemicPrepLevel < 3);
            btnPandemic.setText(state.pandemicPrepLevel >= 3 ? "Max Preparedness" : "Upgrade ($3M)");

            // Currency Peg
            if (state.currencyPegTargetId != null) {
                com.millenium.presidentsim.domain.model.CountryState pegTarget = state.countries.get(state.currencyPegTargetId);
                pegLine.setText("Pegged to " + (pegTarget != null ? pegTarget.country.name : "?")
                        + ". Inflation -2/mo. Cannot print money or change interest rate.");
                btnPeg.setText("Break Peg (+15 inflation)");
            } else {
                pegLine.setText("No peg. Peg to a strong friendly nation to stabilize inflation.");
                btnPeg.setText("Peg to Strongest Ally");
            }

            // Whistleblower
            whistleLine.setText(state.whistleblowerActive
                    ? "ACTIVE — Corruption -3/mo. 20% chance of scandal per turn."
                    : "Not active. Enable to fight corruption at risk of scandals.");
            btnWhistle.setText(state.whistleblowerActive ? "Disable Whistleblowers" : "Enable Whistleblowers");

            // Foreign Base
            if (state.foreignBaseActive) {
                com.millenium.presidentsim.domain.model.CountryState baseAlly = state.countries.get(state.foreignBaseAllyId);
                baseLine.setText("ACTIVE — " + (baseAlly != null ? baseAlly.country.name : "?")
                        + " base. +$2M/mo rent, +100 mil deterrence. Civil liberties -1/mo.");
                btnBase.setText("Evict Base (-relations)");
            } else {
                baseLine.setText("No foreign base. Invite strongest ally for military + rent income.");
                btnBase.setText("Invite Foreign Base");
            }

            // Pension Fund
            pensionLine.setText(state.pensionFundActive
                    ? "ACTIVE — $2M/mo. +1 approval/mo, workers happy, +8 legacy."
                    : "Not active. Establish for worker approval and legacy bonus.");
            btnPension.setText(state.pensionFundActive ? "Defund Pension (-8 approval)" : "Establish Pension ($2M/mo)");

            // Space Tourism
            int milestones = state.spaceMilestonesCompleted.size();
            if (state.spaceTourismActive) {
                spaceTourLine.setText("ACTIVE — Revenue: " + Money.format(state.spaceTourismRevenue)
                        + "/mo. Milestones: " + milestones + ". +1 cultural influence/mo.");
                btnSpaceTour.setText("End Space Tourism");
            } else {
                spaceTourLine.setText("Requires 2+ space milestones (current: " + milestones + ").");
                btnSpaceTour.setText("Launch Space Tourism");
                btnSpaceTour.setEnabled(milestones >= 2);
            }

            // Digital Currency
            digitalLine.setText(state.digitalCurrencyActive
                    ? "ACTIVE — Corruption -2/mo, GDP +$400K/mo. Civil liberties -2/mo."
                    : "Not active. $7M to launch. Reduces corruption, boosts GDP, surveillance cost.");
            btnDigital.setText(state.digitalCurrencyActive ? "Repeal Digital Currency" : "Launch ($7M)");

            // Free Trade Zone
            ftzLine.setText(state.freeTradeZoneActive
                    ? "ACTIVE — +$800K GDP/mo. Foreign investment up. Workers -1/mo, Business +1/mo."
                    : "Not active. $5M to designate. Boosts GDP + foreign relations.");
            btnFTZ.setText(state.freeTradeZoneActive ? "Close Trade Zone" : "Designate ($5M)");

            // Climate Engineering
            if (state.climateEngineeringActive) {
                climateEngLine.setText("ACTIVE — Weather locked to CLEAR. No drought/heatwave/monsoon.");
                btnClimateEng.setEnabled(false);
                btnClimateEng.setText("Activated");
            } else {
                climateEngLine.setText("$10M geoengineering. Permanently eliminates bad weather. Angers climate accord.");
                btnClimateEng.setEnabled(true);
            }

            // Public Housing
            housingLine.setText("Level: " + state.publicHousingLevel + " / 3"
                    + (state.publicHousingLevel > 0 ? "  •  +1 approval/mo, workers +1/mo" : ""));
            btnHousing.setEnabled(state.publicHousingLevel < 3);
            btnHousing.setText(state.publicHousingLevel >= 3 ? "Max Level" : "Upgrade ($4M)");

            // War Bonds
            boolean atWar = !state.wars.isEmpty();
            if (state.warBondDebtRemaining > 0) {
                warBondLine.setText("Bonds issued: " + state.warBondsIssued + "/3. Debt: "
                        + Money.format(state.warBondDebtRemaining)
                        + (atWar ? " (repayment paused during war)" : " repaying..."));
            } else {
                warBondLine.setText(atWar ? "At war — issue bonds for $5M instant cash." : "No active bonds. Only available during war.");
            }
            btnWarBond.setEnabled(atWar && state.warBondsIssued < 3);

            // Mercenaries
            mercLine.setText("Active contracts: " + state.mercenaryContracts.size() + " / 2"
                    + (state.mercenaryContracts.isEmpty() ? "" : "  •  +50 mil per contract (12mo)"));
            btnMerc.setEnabled(state.mercenaryContracts.size() < 2);

            // Bunker
            if (state.bunkerBuilt) {
                bunkerLine.setText("BUILT — Absorbs one doomsday catastrophe. Destroyed on use.");
                btnBunker.setEnabled(false);
                btnBunker.setText("Bunker Built");
            } else {
                bunkerLine.setText("Not built. $12M insurance against doomsday clock catastrophe.");
            }

            // Veterans
            vetLine.setText("Wars fought: " + state.warsFoughtTotal
                    + (state.warsFoughtTotal > 0 ? "  •  Funding: " + (state.veteransFundingActive ? "ON ($" + state.warsFoughtTotal + "M/mo)" : "OFF (-2 approval/mo!)") : ""));
            btnVet.setEnabled(state.warsFoughtTotal > 0);
            btnVet.setText(state.veteransFundingActive ? "Cut Funding" : "Fund Veterans");

            // Reserve Corps
            if (state.reserveCorpsBuilt) {
                reserveLine.setText("BUILT — Disaster damage -50% (stacks with Relief Agency).");
                btnReserve.setEnabled(false);
                btnReserve.setText("Corps Built");
            } else {
                reserveLine.setText("$2M for permanent emergency responders. +3 approval on build.");
            }

            // Debt-Nature
            boolean swapReady = state.nationalDebt >= 10_000_000L && state.month - state.lastDebtNatureSwapMonth >= 24;
            debtNatureLine.setText("Debt: " + Money.format(state.nationalDebt) + "  •  Pollution: " + state.pollution
                    + (swapReady ? "  •  Ready to swap!" : ""));
            btnDebtNature.setEnabled(swapReady);

            // Successor
            if (state.successor != null) {
                successorLine.setText("VP: " + state.successor.label
                        + (state.successorUsed ? " (USED — no longer shields)" : " — shields from assassination."));
                for (int i = 0; i < successorButtons.getChildCount(); i++) successorButtons.getChildAt(i).setEnabled(false);
            } else {
                successorLine.setText("No VP. Appoint one for passive bonus + assassination insurance ($2M).");
            }

            // Stockpile
            int oilHeld = state.resourceStockpile.getOrDefault("OIL", 0);
            int goldHeld = state.resourceStockpile.getOrDefault("GOLD", 0);
            int totalHeld = 0;
            for (int val : state.resourceStockpile.values()) totalHeld += val;
            stockpileLine.setText("Oil: " + oilHeld + "  •  Gold: " + goldHeld + "  •  Total: " + totalHeld + "/10"
                    + "  •  Market: " + state.marketIndex);

            // Maintenance Fund
            maintLine.setText(state.maintenanceFundActive
                    ? "ACTIVE — $1M/mo. Buildings never decay."
                    : "Not active. Buildings decay after 60 months without it.");
            btnMaint.setText(state.maintenanceFundActive ? "Deactivate Fund" : "Activate ($1M/mo)");

            // Cyber Insurance
            cyberInsLine.setText(state.cyberInsuranceActive
                    ? "ACTIVE — $1M/mo premium. Covers 80% of cyber attack losses."
                    : "Not active. $1M/mo to insure against AI cyber attacks.");
            btnCyberIns.setText(state.cyberInsuranceActive ? "Cancel Insurance" : "Buy Insurance ($1M/mo)");

            // Crypto Mining
            if (state.cryptoMiningActive) {
                long rev = state.energyIndex * 50L;
                cryptoLine.setText("ACTIVE — $" + rev + "K/mo revenue. Pollution +3/mo. Energy: " + state.energyIndex);
                btnCrypto.setText("Stop Mining");
            } else {
                cryptoLine.setText("Requires energy >= 50 (have " + state.energyIndex + "). Revenue = energy × $50K/mo.");
                btnCrypto.setText("Start Mining");
                btnCrypto.setEnabled(state.energyIndex >= 50);
            }

            // Crisis Hotline
            boolean hotlineActive = state.month < state.hotlineProtectionEndMonth;
            boolean hotlineReady = state.month - state.lastHotlineMonth >= 12;
            if (hotlineActive) {
                hotlineLine.setText("ACTIVE — War declarations blocked for " + (state.hotlineProtectionEndMonth - state.month) + " more months.");
                btnHotline.setEnabled(false);
            } else {
                hotlineLine.setText(hotlineReady ? "$2M to prevent AI war declarations for 6 months." : "Cooldown: " + (12 - (state.month - state.lastHotlineMonth)) + "mo.");
                btnHotline.setEnabled(hotlineReady);
            }

            // Festival
            boolean festReady = state.month - state.lastFestivalMonth >= 12;
            festivalLine.setText(festReady ? "Ready! $500K for +3 approval, +1 culture, tourism boost." : "Cooldown: " + (12 - (state.month - state.lastFestivalMonth)) + "mo.");
            btnFestival.setEnabled(festReady);

            // Citizen Protection
            citizenProtLine.setText(state.citizenProtectionActive
                    ? "ACTIVE — $1.5M/mo. Assassination -40%, defense +10%."
                    : "Not active. Protects citizens and reduces assassination risk.");
            btnCitizenProt.setText(state.citizenProtectionActive ? "Deactivate" : "Activate ($1.5M/mo)");

            // Cabinet Meeting
            boolean cabReady = state.month - state.lastCabinetMeetingMonth >= 6;
            cabinetMeetLine.setText(cabReady ? "$1M — pick one emergency boost." : "Cooldown: " + (6 - (state.month - state.lastCabinetMeetingMonth)) + "mo.");
            btnCabEcon.setEnabled(cabReady); btnCabMil.setEnabled(cabReady); btnCabAppr.setEnabled(cabReady);

            // Propaganda Blitz
            if (state.propagandaBlitzActive) {
                blitzLine.setText("ACTIVE — +2 approval/mo. " + (state.propagandaBlitzEndMonth - state.month) + " months left.");
                btnBlitz.setEnabled(false);
            } else {
                blitzLine.setText("$3M for +2 approval/mo for 3 months. Stronger than single propaganda.");
                btnBlitz.setEnabled(true);
            }

            // Legacy Speech
            int maxMo = 240 + state.maxGameMonthsExtension;
            if (state.legacySpeechGiven) {
                speechLine.setText("DELIVERED — +5 legacy, +3 approval.");
                btnSpeech.setEnabled(false);
            } else {
                boolean inFinal = state.month >= maxMo - 12;
                speechLine.setText(inFinal ? "Final year. Address the nation for +5 legacy." : "Available in final 12 months (month " + (maxMo - 12) + "+).");
                btnSpeech.setEnabled(inFinal);
            }

            // Counter-Propaganda
            boolean pcReady = state.month - state.lastPropCounterMonth >= 6;
            propCounterLine.setText(pcReady ? "$2M to counter enemy propaganda. +3 approval, +2 democratic relations." : "Cooldown: " + (6 - (state.month - state.lastPropCounterMonth)) + "mo.");
            btnPropCounter.setEnabled(pcReady);
        });
    }

    private void showMissionControl() {
        com.millenium.presidentsim.domain.model.GameState st = vm.state().getValue();
        if (st == null) return;
        // Find next uncompleted milestone in order
        SpaceMilestone next = null;
        for (SpaceMilestone m : SpaceMilestone.values()) {
            if (!st.spaceMilestonesCompleted.contains(m.name())) { next = m; break; }
        }
        if (next == null) {
            new AlertDialog.Builder(requireContext()).setTitle("🚀 Mission Control")
                    .setMessage("All milestones complete! The stars are yours.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        final SpaceMilestone milestone = next;
        boolean hasTech = st.player().researched.contains("space_program");
        boolean hasCenter = false;
        for (com.millenium.presidentsim.domain.model.Building b : st.player().buildings)
            if (b.type == com.millenium.presidentsim.domain.model.BuildingType.SPACE_CENTER && b.active) hasCenter = true;
        boolean funds = st.player().treasury >= milestone.cost;
        boolean idle = st.activeSpaceMission == null;
        String checklist = "NEXT MISSION: " + milestone.label
                + "\n\n— GO / NO-GO CHECKLIST —"
                + "\n" + (hasTech ? "✅" : "❌") + " Space Program tech"
                + "\n" + (hasCenter ? "✅" : "❌") + " Space Center built"
                + "\n" + (funds ? "✅" : "❌") + " Funds ($" + (milestone.cost / 1_000_000) + "M)"
                + "\n" + (idle ? "✅" : "❌") + " Launch pad clear"
                + "\n\n" + (hasTech && hasCenter && funds && idle ? "ALL SYSTEMS GO 🚀" : "MISSION SCRUBBED — fix red items.");
        AlertDialog.Builder b = new AlertDialog.Builder(requireContext())
                .setTitle("🚀 Mission Control")
                .setMessage(checklist)
                .setNegativeButton("Abort", null);
        if (hasTech && hasCenter && funds && idle) {
            b.setPositiveButton("3… 2… 1… LAUNCH!", (d, w) -> vm.launchSpace(milestone));
        }
        b.show();
    }
}
