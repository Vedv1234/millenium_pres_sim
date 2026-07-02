package com.millenium.presidentsim.ui.screens;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.Amendment;
import com.millenium.presidentsim.domain.model.AnthemTheme;
import com.millenium.presidentsim.domain.model.LegacyProject;
import com.millenium.presidentsim.domain.model.NaturalDeposit;
import com.millenium.presidentsim.domain.model.RefugeeCamp;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

public class GovernanceFragment extends Fragment {

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_governance, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        GameViewModel vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        TextView creditLine = v.findViewById(R.id.creditLine);
        TextView libertyLine = v.findViewById(R.id.libertyLine);
        TextView diasporaLine = v.findViewById(R.id.diasporaLine);
        TextView blackMarketLine = v.findViewById(R.id.blackMarketLine);
        TextView depositsLine = v.findViewById(R.id.depositsLine);
        TextView amendInfo = v.findViewById(R.id.amendInfo);
        Button btnRaid = v.findViewById(R.id.btnRaid);
        LinearLayout amendButtons = v.findViewById(R.id.amendButtons);

        btnRaid.setOnClickListener(view -> vm.raidBlackMarket());

        // Static amendment buttons
        amendButtons.removeAllViews();
        for (Amendment a : Amendment.values()) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setPadding(20, 16, 20, 16);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 8;
            amendButtons.addView(row, lp);

            TextView title = new TextView(getContext());
            title.setText(a.title);
            title.setTextColor(0xFFFFFFFF);
            title.setTypeface(title.getTypeface(), Typeface.BOLD);
            row.addView(title);

            TextView desc = new TextView(getContext());
            desc.setText(a.description);
            desc.setTextColor(0xB3FFFFFF);
            desc.setTextSize(12);
            desc.setPadding(0, 4, 0, 8);
            row.addView(desc);

            Button btn = new Button(getContext());
            btn.setText("Pass Amendment");
            btn.setTag(a);
            btn.setOnClickListener(view -> vm.passAmendment(a));
            row.addView(btn);
        }

        // Anthem + culture + camps
        TextView cultureLine = v.findViewById(R.id.cultureLine);
        TextView anthemLine = v.findViewById(R.id.anthemLine);
        LinearLayout anthemButtons = v.findViewById(R.id.anthemButtons);
        TextView campLine = v.findViewById(R.id.campLine);

        for (AnthemTheme t : AnthemTheme.values()) {
            Button ab = new Button(getContext());
            ab.setText(t.label + " — " + t.description);
            ab.setAllCaps(false);
            ab.setTag(t);
            ab.setOnClickListener(view -> vm.composeAnthem(t));
            anthemButtons.addView(ab, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // Legacy project buttons
        TextView legacyLine = v.findViewById(R.id.legacyLine);
        LinearLayout legacyButtons = v.findViewById(R.id.legacyButtons);
        for (LegacyProject lp : LegacyProject.values()) {
            Button lb = new Button(getContext());
            lb.setText(lp.label + " — " + Money.format(lp.cost) + " / " + lp.months + "mo");
            lb.setAllCaps(false);
            lb.setTag(lp);
            lb.setOnClickListener(view -> vm.startLegacyProject(lp));
            legacyButtons.addView(lb, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // Trade bloc
        TextView blocLine = v.findViewById(R.id.blocLine);
        Button btnBloc = v.findViewById(R.id.btnBloc);
        btnBloc.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().tradeBloc != null) {
                vm.leaveTradeBloc();
            } else {
                vm.formTradeBloc("Alliance Economic Zone");
            }
        });

        // Diplomatic immunity
        Button btnImmunity = v.findViewById(R.id.btnImmunity);
        btnImmunity.setOnClickListener(view -> vm.toggleDiplomaticImmunity());

        // Marriage
        TextView marriageLine = v.findViewById(R.id.marriageLine);
        Button btnMarriage = v.findViewById(R.id.btnMarriage);
        btnMarriage.setOnClickListener(view -> vm.dissolveMarriage());

        // Resettlement
        Button btnResettle = v.findViewById(R.id.btnResettle);
        btnResettle.setOnClickListener(view -> vm.resettleRefugees());

        // Tribunal
        TextView tribunalLine = v.findViewById(R.id.tribunalLine);

        // Census
        TextView censusLine = v.findViewById(R.id.censusLine);
        Button btnCensus = v.findViewById(R.id.btnCensus);
        btnCensus.setOnClickListener(view -> vm.triggerEarlyCensus());

        // FIA
        TextView fiaLine = v.findViewById(R.id.fiaLine);
        Button btnFIA = v.findViewById(R.id.btnFIA);
        btnFIA.setOnClickListener(view -> vm.upgradeFIA());

        // Debt ceiling
        TextView debtLine = v.findViewById(R.id.debtLine);
        Button btnRaiseCeiling = v.findViewById(R.id.btnRaiseCeiling);
        Button btnAusterity = v.findViewById(R.id.btnAusterity);
        btnRaiseCeiling.setOnClickListener(view -> vm.raiseDebtCeiling());
        btnAusterity.setOnClickListener(view -> vm.toggleAusterity());

        // Climate accords
        TextView climateLine = v.findViewById(R.id.climateLine);
        Button btnClimate = v.findViewById(R.id.btnClimate);
        btnClimate.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().climateAccordSigned) {
                vm.leaveClimateAccord();
            } else {
                vm.joinClimateAccord();
            }
        });

        // State funeral
        TextView funeralLine = v.findViewById(R.id.funeralLine);
        Button btnHostFuneral = v.findViewById(R.id.btnHostFuneral);
        Button btnSkipFuneral = v.findViewById(R.id.btnSkipFuneral);
        btnHostFuneral.setOnClickListener(view -> vm.hostStateFuneral());
        btnSkipFuneral.setOnClickListener(view -> vm.skipStateFuneral());

        // Underground economy
        TextView undergroundLine = v.findViewById(R.id.undergroundLine);
        Button btnCrackdown = v.findViewById(R.id.btnCrackdown);
        btnCrackdown.setOnClickListener(view -> vm.toggleUndergroundCrackdown());

        // National Archives
        TextView archivesLine = v.findViewById(R.id.archivesLine);
        Button btnArchives = v.findViewById(R.id.btnArchives);
        btnArchives.setOnClickListener(view -> vm.buildArchives());

        // Intel Alliance
        TextView intelAllianceLine = v.findViewById(R.id.intelAllianceLine);
        Button btnIntelAlliance = v.findViewById(R.id.btnIntelAlliance);
        btnIntelAlliance.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().intelAllianceActive) {
                vm.disbandIntelAlliance();
            } else {
                vm.formIntelAlliance();
            }
        });

        // Disaster Relief
        TextView disasterLine = v.findViewById(R.id.disasterLine);
        Button btnDisaster = v.findViewById(R.id.btnDisaster);
        btnDisaster.setOnClickListener(view -> vm.upgradeDisasterRelief());

        // National Brand
        TextView brandLine = v.findViewById(R.id.brandLine);
        LinearLayout brandButtons = v.findViewById(R.id.brandButtons);
        for (com.millenium.presidentsim.domain.model.NationalBrand nb : com.millenium.presidentsim.domain.model.NationalBrand.values()) {
            Button bb = new Button(getContext());
            bb.setText(nb.label + " — " + nb.description);
            bb.setAllCaps(false);
            bb.setTag(nb);
            bb.setOnClickListener(view -> vm.chooseNationalBrand(nb));
            brandButtons.addView(bb, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // National Service
        TextView serviceLine = v.findViewById(R.id.serviceLine);
        RadioGroup serviceGroup = v.findViewById(R.id.serviceGroup);
        serviceGroup.setOnCheckedChangeListener((g, id) -> {
            com.millenium.presidentsim.domain.model.NationalServiceType svc;
            if (id == R.id.svcVoluntary) svc = com.millenium.presidentsim.domain.model.NationalServiceType.VOLUNTARY;
            else if (id == R.id.svcMandatory) svc = com.millenium.presidentsim.domain.model.NationalServiceType.MANDATORY;
            else svc = com.millenium.presidentsim.domain.model.NationalServiceType.NONE;
            vm.setNationalService(svc);
        });

        // Offshore Banking
        TextView offshoreLine = v.findViewById(R.id.offshoreLine);
        Button btnOffshore = v.findViewById(R.id.btnOffshore);
        btnOffshore.setOnClickListener(view -> vm.toggleOffshoreBanking());

        // Energy Export
        TextView energyExLine = v.findViewById(R.id.energyExLine);
        Button btnEnergyEx = v.findViewById(R.id.btnEnergyEx);
        btnEnergyEx.setOnClickListener(view -> vm.toggleEnergyExport());

        // Health Insurance
        TextView healthInsLine = v.findViewById(R.id.healthInsLine);
        Button btnHealthIns = v.findViewById(R.id.btnHealthIns);
        btnHealthIns.setOnClickListener(view -> vm.toggleHealthInsurance());

        // Film Studio
        TextView filmLine = v.findViewById(R.id.filmLine);
        Button btnFilm = v.findViewById(R.id.btnFilm);
        btnFilm.setOnClickListener(view -> vm.buildFilmStudio());

        // Federal Reserve
        TextView fedLine = v.findViewById(R.id.fedLine);
        Button btnFed = v.findViewById(R.id.btnFed);
        btnFed.setOnClickListener(view -> vm.establishFederalReserve());

        // Agricultural Subsidy
        TextView agriLine = v.findViewById(R.id.agriLine);
        Button btnAgri = v.findViewById(R.id.btnAgri);
        btnAgri.setOnClickListener(view -> vm.toggleAgriSubsidy());

        // Cyber Espionage Ring
        TextView cyberRingLine = v.findViewById(R.id.cyberRingLine);
        Button btnCyberRing = v.findViewById(R.id.btnCyberRing);
        btnCyberRing.setOnClickListener(view -> vm.toggleCyberEspionageRing());

        // National Monument
        TextView monumentLine = v.findViewById(R.id.monumentLine);
        Button btnMonument = v.findViewById(R.id.btnMonument);
        btnMonument.setOnClickListener(view -> vm.buildMonument());

        // Refugee Integration
        TextView integrateLine = v.findViewById(R.id.integrateLine);
        Button btnIntegrate = v.findViewById(R.id.btnIntegrate);
        btnIntegrate.setOnClickListener(view -> vm.integrateRefugees());

        // Campaign Fund
        TextView campaignLine = v.findViewById(R.id.campaignLine);
        v.findViewById(R.id.btnCampaign1).setOnClickListener(view -> vm.investCampaignFund(1_000_000));
        v.findViewById(R.id.btnCampaign3).setOnClickListener(view -> vm.investCampaignFund(3_000_000));
        v.findViewById(R.id.btnCampaign5).setOnClickListener(view -> vm.investCampaignFund(5_000_000));

        // Firewall
        TextView firewallLine = v.findViewById(R.id.firewallLine);
        Button btnFirewall = v.findViewById(R.id.btnFirewall);
        btnFirewall.setOnClickListener(view -> vm.toggleNationalFirewall());

        // Gold Standard
        TextView goldStdLine = v.findViewById(R.id.goldStdLine);
        Button btnGoldStd = v.findViewById(R.id.btnGoldStd);
        btnGoldStd.setOnClickListener(view -> vm.toggleGoldStandard());

        // Aid Agency
        TextView aidAgencyLine = v.findViewById(R.id.aidAgencyLine);
        Button btnAidAgency = v.findViewById(R.id.btnAidAgency);
        btnAidAgency.setOnClickListener(view -> vm.toggleAidAgency());

        // Stimulus
        TextView stimulusLine = v.findViewById(R.id.stimulusLine);
        Button btnStimulus = v.findViewById(R.id.btnStimulus);
        btnStimulus.setOnClickListener(view -> vm.emergencyStimulus());

        // Martial Law
        TextView martialLine = v.findViewById(R.id.martialLine);
        Button btnMartial = v.findViewById(R.id.btnMartial);
        btnMartial.setOnClickListener(view -> {
            if (vm.state().getValue() != null && vm.state().getValue().martialLawActive) vm.endMartialLaw();
            else vm.declareMartialLaw();
        });

        // Asteroid Mining
        TextView asteroidLine = v.findViewById(R.id.asteroidLine);
        Button btnAsteroid = v.findViewById(R.id.btnAsteroid);
        btnAsteroid.setOnClickListener(view -> vm.launchAsteroidMining());

        // National ID
        TextView natIdLine = v.findViewById(R.id.natIdLine);
        Button btnNatId = v.findViewById(R.id.btnNatId);
        btnNatId.setOnClickListener(view -> vm.buildNationalId());

        // FDI
        TextView fdiLine = v.findViewById(R.id.fdiLine);
        Button btnFdi = v.findViewById(R.id.btnFdi);
        btnFdi.setOnClickListener(view -> vm.toggleFdi());

        // Presidential Library
        TextView presLibLine = v.findViewById(R.id.presLibLine);
        Button btnPresLib = v.findViewById(R.id.btnPresLib);
        btnPresLib.setOnClickListener(view -> vm.buildPresidentialLibrary());

        // Convention
        TextView conventionLine = v.findViewById(R.id.conventionLine);
        Button btnConvention = v.findViewById(R.id.btnConvention);
        btnConvention.setOnClickListener(view -> vm.callConvention());
        LinearLayout reformButtons = v.findViewById(R.id.reformButtons);
        for (com.millenium.presidentsim.domain.model.ConstitutionalReform cr : com.millenium.presidentsim.domain.model.ConstitutionalReform.values()) {
            Button rb = new Button(getContext());
            rb.setText(cr.label + " — " + cr.description);
            rb.setAllCaps(false);
            rb.setOnClickListener(view -> vm.chooseReform(cr));
            reformButtons.addView(rb, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        // Arms Factory
        TextView armsFactLine = v.findViewById(R.id.armsFactLine);
        Button btnArmsFact = v.findViewById(R.id.btnArmsFact);
        btnArmsFact.setOnClickListener(view -> vm.toggleArmsFactory());

        // Doomsday Vault
        TextView vaultLine = v.findViewById(R.id.vaultLine);
        Button btnVault = v.findViewById(R.id.btnVault);
        btnVault.setOnClickListener(view -> vm.buildDoomsdayVault());

        // Retirement Fund
        TextView retireLine = v.findViewById(R.id.retireLine);
        Button btnRetire = v.findViewById(R.id.btnRetire);
        btnRetire.setOnClickListener(view -> vm.toggleRetirementFund());

        // World Government
        TextView worldGovLine = v.findViewById(R.id.worldGovLine);
        Button btnWorldGov = v.findViewById(R.id.btnWorldGov);
        btnWorldGov.setOnClickListener(view -> vm.proposeWorldGovernment());

        // Economic Union
        TextView econUnionLine = v.findViewById(R.id.econUnionLine);
        Button btnEconUnion = v.findViewById(R.id.btnEconUnion);
        btnEconUnion.setOnClickListener(view -> vm.upgradeToEconomicUnion());

        // Memoir
        TextView memoirLine = v.findViewById(R.id.memoirLine);
        Button btnMemoir = v.findViewById(R.id.btnMemoir);
        btnMemoir.setOnClickListener(view -> vm.writeMemoir());

        // Emergency Broadcast
        TextView broadcastLine = v.findViewById(R.id.broadcastLine);
        Button btnBroadcast = v.findViewById(R.id.btnBroadcast);
        btnBroadcast.setOnClickListener(view -> vm.buildEmergencyBroadcast());

        // Mega Summit
        TextView megaSummitLine = v.findViewById(R.id.megaSummitLine);
        Button btnMegaSummit = v.findViewById(R.id.btnMegaSummit);
        btnMegaSummit.setOnClickListener(view -> vm.hostMegaSummit());

        // Space Colony
        TextView colonyLine = v.findViewById(R.id.colonyLine);
        Button btnColony = v.findViewById(R.id.btnColony);
        btnColony.setOnClickListener(view -> vm.launchSpaceColony());

        // Nuclear Disarmament
        TextView disarmLine = v.findViewById(R.id.disarmLine);
        Button btnDisarm = v.findViewById(R.id.btnDisarm);
        btnDisarm.setOnClickListener(view -> vm.proposeNuclearDisarmament());

        // Global Health
        TextView globalHealthLine = v.findViewById(R.id.globalHealthLine);
        Button btnGlobalHealth = v.findViewById(R.id.btnGlobalHealth);
        btnGlobalHealth.setOnClickListener(view -> vm.toggleGlobalHealth());

        // Time Capsule
        TextView capsuleLine = v.findViewById(R.id.capsuleLine);
        Button btnCapsule = v.findViewById(R.id.btnCapsule);
        btnCapsule.setOnClickListener(view -> vm.buryTimeCapsule());

        // Amnesty
        TextView amnestyLine = v.findViewById(R.id.amnestyLine);
        Button btnAmnesty = v.findViewById(R.id.btnAmnesty);
        btnAmnesty.setOnClickListener(view -> vm.grantAmnesty());

        // Terraform
        TextView terraformLine = v.findViewById(R.id.terraformLine);
        Button btnTerraform = v.findViewById(R.id.btnTerraform);
        btnTerraform.setOnClickListener(view -> vm.launchTerraform());

        // Disaster Fund
        TextView dFundLine = v.findViewById(R.id.dFundLine);
        Button btnDFund = v.findViewById(R.id.btnDFund);
        btnDFund.setOnClickListener(view -> vm.fillDisasterFund());

        // Cultural Revolution
        TextView cultRevLine = v.findViewById(R.id.cultRevLine);
        Button btnCultRev = v.findViewById(R.id.btnCultRev);
        btnCultRev.setOnClickListener(view -> vm.attemptCulturalRevolution());

        // Referendum
        TextView referendumLine = v.findViewById(R.id.referendumLine);
        Button btnReferendum = v.findViewById(R.id.btnReferendum);
        btnReferendum.setOnClickListener(view -> vm.holdReferendum());

        // Doomsday Override
        TextView doomOverLine = v.findViewById(R.id.doomOverLine);
        Button btnDoomOver = v.findViewById(R.id.btnDoomOver);
        btnDoomOver.setOnClickListener(view -> vm.doomsdayOverride());

        // Debt Jubilee
        TextView jubileeLine = v.findViewById(R.id.jubileeLine);
        Button btnJubilee = v.findViewById(R.id.btnJubilee);
        btnJubilee.setOnClickListener(view -> vm.debtJubilee());

        // AI Lab
        TextView aiLabLine = v.findViewById(R.id.aiLabLine);
        Button btnAiLab = v.findViewById(R.id.btnAiLab);
        btnAiLab.setOnClickListener(view -> vm.buildAiLab());

        // Coalition
        TextView coalitionLine = v.findViewById(R.id.coalitionLine);
        Button btnCoalition = v.findViewById(R.id.btnCoalition);
        btnCoalition.setOnClickListener(view -> vm.toggleCoalition());

        // Strategic Reserve
        TextView reserveFundLine = v.findViewById(R.id.reserveFundLine);
        Button btnReserveFund = v.findViewById(R.id.btnReserveFund);
        btnReserveFund.setOnClickListener(view -> vm.fundStrategicReserve());

        // Science Prize
        TextView sciPrizeLine = v.findViewById(R.id.sciPrizeLine);
        Button btnSciPrize = v.findViewById(R.id.btnSciPrize);
        btnSciPrize.setOnClickListener(view -> vm.toggleSciencePrize());

        // Diaspora Bonds
        TextView diasporaBondLine = v.findViewById(R.id.diasporaBondLine);
        Button btnDiasporaBond = v.findViewById(R.id.btnDiasporaBond);
        btnDiasporaBond.setOnClickListener(view -> vm.sellDiasporaBonds());

        // Mourning
        TextView mourningLine = v.findViewById(R.id.mourningLine);
        Button btnMourning = v.findViewById(R.id.btnMourning);
        btnMourning.setOnClickListener(view -> vm.declareMourning());

        // Transport Network
        TextView transportLine = v.findViewById(R.id.transportLine);
        Button btnTransport2 = v.findViewById(R.id.btnTransport2);
        btnTransport2.setOnClickListener(view -> vm.upgradeTransport2());

        // Strategic Reserve
        TextView reserveLine2 = v.findViewById(R.id.reserveLine2);
        Button btnReserve2 = v.findViewById(R.id.btnReserve2);
        btnReserve2.setOnClickListener(view -> vm.buildStrategicReserve());

        // Immigration
        TextView immigrationLine = v.findViewById(R.id.immigrationLine);
        RadioGroup immigrationGroup = v.findViewById(R.id.immigrationGroup);
        immigrationGroup.setOnCheckedChangeListener((g, id) -> {
            com.millenium.presidentsim.domain.model.ImmigrationPolicy pol;
            if (id == R.id.immOpen) pol = com.millenium.presidentsim.domain.model.ImmigrationPolicy.OPEN;
            else if (id == R.id.immClosed) pol = com.millenium.presidentsim.domain.model.ImmigrationPolicy.CLOSED;
            else pol = com.millenium.presidentsim.domain.model.ImmigrationPolicy.BALANCED;
            vm.setImmigrationPolicy(pol);
        });

        // Public Wages
        TextView wagesLine = v.findViewById(R.id.wagesLine);
        RadioGroup wagesGroup = v.findViewById(R.id.wagesGroup);
        wagesGroup.setOnCheckedChangeListener((g, id) -> {
            int lvl = id == R.id.wageLow ? 1 : id == R.id.wageHigh ? 3 : 2;
            vm.setPublicWages(lvl);
        });

        // Carbon Credits
        TextView carbonLine = v.findViewById(R.id.carbonLine);
        Button btnCarbon = v.findViewById(R.id.btnCarbon);
        btnCarbon.setOnClickListener(view -> vm.sellCarbonCredits());

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            creditLine.setText("Rating: " + state.creditRating.label
                    + "  •  Loan rate: " + (state.creditRating.loanRateBps / 100.0) + "%"
                    + "  •  Treaty penalty: " + (state.creditRating.treatyPenalty > 0 ? "+" : "")
                    + state.creditRating.treatyPenalty);

            libertyLine.setText("Index: " + state.civilLiberties + " / 100"
                    + "  •  " + (state.civilLiberties > 70 ? "Free society (+edu bonus)"
                    : state.civilLiberties < 30 ? "Repressive (brain drain)" : "Moderate"));

            diasporaLine.setText("Citizens abroad: " + (state.diasporaSize / 1000) + "K"
                    + "  •  Monthly remittances: " + Money.format(state.diasporaRemittances));

            if (state.blackMarketActive) {
                blackMarketLine.setText("ACTIVE — illicit income: "
                        + Money.format(state.blackMarketIncome) + "/mo (erodes education & approval)");
                btnRaid.setVisibility(View.VISIBLE);
            } else {
                blackMarketLine.setText("Inactive (emerges when corruption > 40).");
                btnRaid.setVisibility(View.GONE);
            }

            StringBuilder dep = new StringBuilder();
            if (state.naturalDeposits.isEmpty()) dep.append("(none discovered yet — happens randomly)");
            else {
                for (NaturalDeposit d : state.naturalDeposits) {
                    dep.append("• ").append(d.name).append(" (+").append(Money.format(d.monthlyGdp)).append(" GDP/yr)\n");
                }
            }
            depositsLine.setText(dep.toString().trim());

            amendInfo.setText("Passed: " + state.amendments.size() + " / 3");
            // Disable passed amendments
            for (int i = 0; i < amendButtons.getChildCount(); i++) {
                LinearLayout row = (LinearLayout) amendButtons.getChildAt(i);
                Button btn = null;
                for (int j = 0; j < row.getChildCount(); j++) {
                    if (row.getChildAt(j) instanceof Button) btn = (Button) row.getChildAt(j);
                }
                if (btn != null) {
                    Amendment a = (Amendment) btn.getTag();
                    boolean passed = state.amendments.contains(a.name());
                    btn.setEnabled(!passed && state.amendments.size() < 3);
                    btn.setText(passed ? "Passed" : "Pass Amendment");
                }
            }

            // Cultural influence
            cultureLine.setText("Soft Power: " + state.culturalInfluence + " / 100"
                    + (state.culturalInfluence > 70 ? "  (dominant — treaties easier, AI less hostile)"
                    : state.culturalInfluence < 30 ? "  (irrelevant on world stage)" : ""));

            // Anthem
            if (state.anthemTheme != null) {
                anthemLine.setText("Theme: " + state.anthemTheme.label + " — " + state.anthemTheme.description);
                for (int i = 0; i < anthemButtons.getChildCount(); i++) anthemButtons.getChildAt(i).setEnabled(false);
            } else {
                anthemLine.setText("Not yet composed. Choose a theme:");
            }

            // Refugee camps
            StringBuilder camps = new StringBuilder();
            if (state.refugeeCamps.isEmpty()) camps.append("(none) — build via events or Diplomacy");
            else {
                for (RefugeeCamp rc : state.refugeeCamps) {
                    camps.append("• Camp (from ").append(rc.sourceCountryId)
                         .append("), upkeep ").append(Money.format(rc.monthlyUpkeep)).append("/mo\n");
                }
            }
            campLine.setText(camps.toString().trim());

            // Legacy project
            if (state.legacyProjectType != null) {
                String status = state.legacyProjectComplete ? "COMPLETE!" :
                        (state.legacyProjectFinishMonth - state.month) + " months remaining";
                legacyLine.setText(state.legacyProjectType.label + " — " + status
                        + "\nReward: " + state.legacyProjectType.reward);
                for (int i = 0; i < legacyButtons.getChildCount(); i++) legacyButtons.getChildAt(i).setEnabled(false);
            } else {
                legacyLine.setText("Choose one grand project (permanent, once per game):");
            }

            // Trade bloc
            if (state.tradeBloc != null) {
                blocLine.setText("Member of '" + state.tradeBloc.name + "' ("
                        + state.tradeBloc.memberIds.size() + " members). +15% route income, mutual defense.");
                btnBloc.setText("Leave Bloc");
            } else {
                blocLine.setText("Not in a bloc. Form one to get trade bonuses with allies.");
                btnBloc.setText("Form Trade Bloc");
            }

            // Diplomatic immunity
            btnImmunity.setText(state.diplomaticImmunityGranted ? "Revoke Immunity" : "Grant Immunity");

            // Marriage
            if (state.marriagePartnerId != null) {
                com.millenium.presidentsim.domain.model.CountryState partner =
                        state.countries.get(state.marriagePartnerId);
                marriageLine.setText("Married to " + (partner != null ? partner.country.name : state.marriagePartnerId)
                        + " (relations locked at 50+, auto-defense).");
                btnMarriage.setVisibility(android.view.View.VISIBLE);
            } else {
                marriageLine.setText("No state marriage. Propose via Diplomacy screen (Visit button on countries with 30+ relations).");
                btnMarriage.setVisibility(android.view.View.GONE);
            }

            // Resettlement
            boolean canResettle = !state.refugeeCamps.isEmpty() && state.month - state.lastResettlementMonth >= 6;
            btnResettle.setEnabled(canResettle);

            // Tribunal
            StringBuilder tb = new StringBuilder();
            if (state.warCrimesConvictions.isEmpty()) tb.append("No convictions filed.");
            else tb.append("Convicted: ").append(String.join(", ", state.warCrimesConvictions));
            if (state.warCrimesAgainstPlayer) tb.append("\nYOU have been convicted.");
            tribunalLine.setText(tb.toString());

            // Census
            if (state.lastCensusMonth >= 0) {
                censusLine.setText("Last census: month " + state.lastCensusMonth
                        + "  •  Urban " + state.censusUrbanPct + "%"
                        + "  •  Literacy " + state.censusLiteracyPct + "%"
                        + "  •  Unemployment " + state.censusUnemploymentPct + "%");
            } else {
                censusLine.setText("No census yet — runs automatically every 12 months.");
            }
            btnCensus.setEnabled(state.month - state.lastCensusMonth >= 3);

            // FIA
            long fiaCost = (state.fiaLevel + 1) * 5L;
            fiaLine.setText("Level: " + state.fiaLevel + " / 3"
                    + "  •  Embassies: " + state.embassies.size()
                    + (state.fiaLevel > 0 ? "  •  Reports every 3mo on embassy nations" : ""));
            btnFIA.setEnabled(state.fiaLevel < 3);
            btnFIA.setText(state.fiaLevel >= 3 ? "FIA Max Level" : "Upgrade FIA ($" + fiaCost + "M)");

            // Debt ceiling
            debtLine.setText("Debt: " + Money.format(state.nationalDebt)
                    + " / Ceiling " + Money.format(state.debtCeiling)
                    + (state.austerityActive ? "  •  AUSTERITY ON" : "")
                    + (state.nationalDebt > state.debtCeiling ? "  •  OVER CEILING!" : ""));
            btnAusterity.setText(state.austerityActive ? "End Austerity" : "Enact Austerity");

            // Climate accords
            if (state.climateAccordSigned) {
                climateLine.setText("SIGNED — " + state.climateAccordMembers.size() + " members."
                        + " Pollution -1/mo. Coal > 2 damages relations.");
                btnClimate.setText("Leave Accord (relations penalty)");
            } else {
                climateLine.setText("Not signed. Join to reduce pollution with other nations.");
                btnClimate.setText("Join Climate Accord");
            }

            // State funeral
            if (state.pendingFuneralLeaderId != null) {
                com.millenium.presidentsim.domain.model.CountryState deceased =
                        state.countries.get(state.pendingFuneralLeaderId);
                funeralLine.setText("Leader of " + (deceased != null ? deceased.country.name : "?")
                        + " has died. Host a state funeral?");
                btnHostFuneral.setVisibility(View.VISIBLE);
                btnSkipFuneral.setVisibility(View.VISIBLE);
            } else {
                funeralLine.setText("No pending funeral.");
                btnHostFuneral.setVisibility(View.GONE);
                btnSkipFuneral.setVisibility(View.GONE);
            }

            // Underground economy
            undergroundLine.setText("Shadow GDP: " + Money.format(state.undergroundGdp)
                    + (state.undergroundCrackdownActive ? "  •  CRACKDOWN ACTIVE ($1M/mo)" : "")
                    + (state.undergroundGdp > 20_000_000L ? "  •  Crime risk HIGH" : ""));
            btnCrackdown.setText(state.undergroundCrackdownActive ? "End Crackdown" : "Crackdown ($1M/mo)");

            // Archives
            if (state.archivesBuilt) {
                archivesLine.setText("BUILT — +10 legacy score, +2 cultural influence/mo.");
                btnArchives.setEnabled(false);
                btnArchives.setText("Archives Built");
            } else {
                archivesLine.setText("Not built. Preserves history for permanent bonuses.");
                btnArchives.setEnabled(true);
            }

            // Intel Alliance
            if (state.intelAllianceActive) {
                intelAllianceLine.setText("ACTIVE — " + state.intelAllianceMembers.size() + " members sharing intel. $1M/mo.");
                btnIntelAlliance.setText("Disband Alliance");
            } else {
                intelAllianceLine.setText("Not active. Need 3+ embassies. Pools intel from all members.");
                btnIntelAlliance.setText("Form Intel Alliance");
                btnIntelAlliance.setEnabled(state.embassies.size() >= 3);
            }

            // Disaster Relief
            disasterLine.setText("Level: " + state.disasterReliefLevel + " / 3"
                    + "  •  Disaster damage -" + (state.disasterReliefLevel * 33) + "%");
            btnDisaster.setEnabled(state.disasterReliefLevel < 3);
            btnDisaster.setText(state.disasterReliefLevel >= 3 ? "Max Level" : "Upgrade ($3M)");

            // National Brand
            if (state.nationalBrand != null) {
                brandLine.setText("Brand: " + state.nationalBrand.label + "\n" + state.nationalBrand.description);
                for (int i = 0; i < brandButtons.getChildCount(); i++) brandButtons.getChildAt(i).setEnabled(false);
            } else {
                brandLine.setText("Choose a permanent national identity (one-time, irreversible):");
            }

            // National Service
            serviceLine.setText("Current: " + state.nationalService.label + "  •  " + state.nationalService.description);
            int svcId = state.nationalService == com.millenium.presidentsim.domain.model.NationalServiceType.VOLUNTARY ? R.id.svcVoluntary
                    : state.nationalService == com.millenium.presidentsim.domain.model.NationalServiceType.MANDATORY ? R.id.svcMandatory
                    : R.id.svcNone;
            if (serviceGroup.getCheckedRadioButtonId() != svcId) {
                serviceGroup.setOnCheckedChangeListener(null);
                serviceGroup.check(svcId);
                serviceGroup.setOnCheckedChangeListener((g, id) -> {
                    com.millenium.presidentsim.domain.model.NationalServiceType svc;
                    if (id == R.id.svcVoluntary) svc = com.millenium.presidentsim.domain.model.NationalServiceType.VOLUNTARY;
                    else if (id == R.id.svcMandatory) svc = com.millenium.presidentsim.domain.model.NationalServiceType.MANDATORY;
                    else svc = com.millenium.presidentsim.domain.model.NationalServiceType.NONE;
                    vm.setNationalService(svc);
                });
            }

            // Offshore Banking
            offshoreLine.setText(state.offshoreBankingActive
                    ? "ACTIVE — +$1.5M/mo capital. Corruption +2/mo. Democratic relations -3/yr."
                    : "Not active. $3M to declare. Attracts foreign capital at corruption cost.");
            btnOffshore.setText(state.offshoreBankingActive ? "Shut Down Haven" : "Declare Haven ($3M)");

            // Energy Export
            if (state.energyExportActive) {
                energyExLine.setText("ACTIVE — Revenue: " + Money.format(state.energyExportRevenue) + "/mo. Energy index: " + state.energyIndex);
                btnEnergyEx.setText("End Export");
            } else {
                energyExLine.setText("Requires energy index >= 60 (current: " + state.energyIndex + ").");
                btnEnergyEx.setText("Start Export");
                btnEnergyEx.setEnabled(state.energyIndex >= 60);
            }

            // Health Insurance
            healthInsLine.setText(state.healthInsuranceActive
                    ? "ACTIVE — $3M/mo. Healthcare +" + Math.min(2, 100 - state.healthcareRating) + "/mo, +1 approval/mo."
                    : "Not active. Universal coverage for healthcare + approval boost.");
            btnHealthIns.setText(state.healthInsuranceActive ? "Defund (-6 approval)" : "Enact ($3M/mo)");

            // Film Studio
            if (state.filmStudioBuilt) {
                filmLine.setText("BUILT — +2 cultural influence/mo, +1 approval/mo. Civil liberties -2/mo.");
                btnFilm.setEnabled(false);
                btnFilm.setText("Studio Built");
            } else {
                filmLine.setText("Not built. Permanent propaganda machine for culture and approval.");
            }

            // Federal Reserve
            if (state.federalReserveEstablished) {
                fedLine.setText("ESTABLISHED — Inflation auto-targets 20%. Loan rates -1%. Permanent.");
                btnFed.setEnabled(false);
                btnFed.setText("Established");
            } else {
                fedLine.setText("Not established. $6M for permanent inflation stabilization + cheaper loans.");
            }

            // Agri Subsidy
            agriLine.setText(state.agriSubsidyActive
                    ? "ACTIVE — Food +3/mo, workers +1/mo. $1.5M/mo."
                    : "Not active. Subsidize farms for food security and faction approval.");
            btnAgri.setText(state.agriSubsidyActive ? "Cut Subsidies (workers -5)" : "Enact ($1.5M/mo)");

            // Cyber Ring
            cyberRingLine.setText(state.cyberEspionageRingActive
                    ? "ACTIVE — Stealing $200K/mo from hostile nations. 10% detection risk."
                    : "Not active. Requires Cyber Defense Lv2+ (current: " + state.cyberDefenseLevel + ").");
            btnCyberRing.setEnabled(state.cyberDefenseLevel >= 2);
            btnCyberRing.setText(state.cyberEspionageRingActive ? "Deactivate Ring" : "Activate Ring");

            // Monument
            if (state.monumentBuilt) {
                monumentLine.setText("BUILT — +3 cultural influence/mo, +15 legacy score. National pride.");
                btnMonument.setEnabled(false);
                btnMonument.setText("Monument Built");
            } else {
                monumentLine.setText("Not built. $8M for permanent culture, approval, legacy, and tourism boost.");
            }

            // Refugee Integration
            integrateLine.setText("Camps: " + state.refugeeCamps.size()
                    + "  •  Previously integrated: " + state.refugeesIntegrated
                    + (state.refugeeCamps.isEmpty() ? "" : "  •  $2M to convert camps into workforce."));
            btnIntegrate.setEnabled(!state.refugeeCamps.isEmpty());

            // Campaign Fund
            int nextElection = ((state.month / 48) + 1) * 48;
            int monthsToElection = nextElection - state.month;
            int bonus = (int)(state.campaignFundInvested / 1_000_000) * 5;
            campaignLine.setText("Next election in " + monthsToElection + " months."
                    + "  •  Invested: " + Money.format(state.campaignFundInvested) + " (+" + bonus + "% at polls)");

            // Firewall
            firewallLine.setText(state.nationalFirewallActive
                    ? "ACTIVE — Events -30%, cyber +20% block. Civil liberties -3/mo, GDP -$300K/mo."
                    : "Not active. $6M to block foreign propaganda and cyber attacks.");
            btnFirewall.setText(state.nationalFirewallActive ? "Dismantle (+3 approval)" : "Build Firewall ($6M)");

            // Gold Standard
            int goldHeld2 = state.resourceStockpile.getOrDefault("GOLD", 0);
            if (state.goldStandardActive) {
                goldStdLine.setText("ACTIVE — Inflation locked at 0%. GDP -$200K/mo. Cannot sell gold.");
                btnGoldStd.setText("Abandon (+10 inflation)");
            } else {
                goldStdLine.setText("Requires 3+ gold stockpile (have " + goldHeld2 + "). Locks inflation to 0%.");
                btnGoldStd.setText("Adopt Gold Standard");
                btnGoldStd.setEnabled(goldHeld2 >= 3);
            }

            // Aid Agency
            aidAgencyLine.setText(state.aidAgencyActive
                    ? "ACTIVE — $1.5M/mo. +2 relations/6mo, +1 culture/mo, +5 legacy."
                    : "Not active. Soft-power investment for long-term diplomacy.");
            btnAidAgency.setText(state.aidAgencyActive ? "Disband Agency" : "Establish ($1.5M/mo)");

            // Stimulus
            boolean stimReady = state.month - state.lastStimulusMonth >= 24;
            boolean stimActive = state.stimulusEndMonth > state.month;
            stimulusLine.setText(stimActive ? "ACTIVE — GDP +20% for " + (state.stimulusEndMonth - state.month) + " more months."
                    : (stimReady ? "Ready. $8M for +20% GDP (6mo) and +5 approval." : "Cooldown: " + (24 - (state.month - state.lastStimulusMonth)) + "mo."));
            btnStimulus.setEnabled(stimReady && !stimActive);

            // Martial Law
            if (state.martialLawActive) {
                int remaining = 12 - (state.month - state.martialLawStartMonth);
                martialLine.setText("ACTIVE — " + remaining + "mo left. Approval -3/mo, liberties -5/mo. Rebellion suppressed.");
                btnMartial.setText("End Martial Law (-5 approval)");
            } else {
                martialLine.setText("Not active. Nuclear option: suppresses rebellion but devastating to approval/liberties.");
                btnMartial.setText("Declare Martial Law");
            }

            // Asteroid Mining
            if (state.asteroidMiningProducing) {
                asteroidLine.setText("PRODUCING — +$3M/mo from asteroid resources. Permanent.");
                btnAsteroid.setEnabled(false);
                btnAsteroid.setText("Producing");
            } else if (state.asteroidMiningLaunched) {
                asteroidLine.setText("Building... " + (state.asteroidMiningCompleteMonth - state.month) + " months until production.");
                btnAsteroid.setEnabled(false);
            } else {
                asteroidLine.setText("Requires 3+ space milestones (have " + state.spaceMilestonesCompleted.size() + "). $15M, 18mo build → $3M/mo.");
                btnAsteroid.setEnabled(state.spaceMilestonesCompleted.size() >= 3);
            }

            // National ID
            if (state.nationalIdBuilt) {
                natIdLine.setText("BUILT — Corruption -2/mo, GDP +$500K/mo, civil liberties -2/mo. Permanent.");
                btnNatId.setEnabled(false);
                btnNatId.setText("Implemented");
            } else {
                natIdLine.setText("$4M permanent. Anti-corruption + tax efficiency at privacy cost.");
            }

            // FDI
            fdiLine.setText(state.fdiPolicyActive
                    ? "OPEN — +$1M GDP/mo. Workers -1/mo, pollution +2/mo."
                    : "Closed. Open to attract foreign investment at social/environmental cost.");
            btnFdi.setText(state.fdiPolicyActive ? "Close FDI" : "Open FDI");

            // Presidential Library
            if (state.presidentialLibraryBuilt) {
                presLibLine.setText("BUILT — +20 legacy score, +5 cultural influence/mo. Your legacy endures.");
                btnPresLib.setEnabled(false);
                btnPresLib.setText("Library Built");
            } else {
                presLibLine.setText("Available after month 120 (current: " + state.month + "). $5M for +20 legacy.");
                btnPresLib.setEnabled(state.month >= 120);
            }

            // Convention
            if (state.conventionReform != null) {
                conventionLine.setText("Reform enacted: " + state.conventionReform.label + ". " + state.conventionReform.description);
                btnConvention.setEnabled(false);
                btnConvention.setText("Convention Complete");
                reformButtons.setVisibility(android.view.View.GONE);
            } else if (state.conventionCalled && state.month >= state.conventionCompleteMonth) {
                conventionLine.setText("Convention ready! Choose a reform:");
                btnConvention.setEnabled(false);
                reformButtons.setVisibility(android.view.View.VISIBLE);
            } else if (state.conventionCalled) {
                conventionLine.setText("Deliberating... " + (state.conventionCompleteMonth - state.month) + " months left.");
                btnConvention.setEnabled(false);
                reformButtons.setVisibility(android.view.View.GONE);
            } else {
                conventionLine.setText("Once per game. $3M, 12-month deliberation, then choose a major reform.");
                reformButtons.setVisibility(android.view.View.GONE);
            }

            // Arms Factory
            armsFactLine.setText(state.armsFactoryActive
                    ? "ACTIVE — +$2M/mo. Doomsday +1/yr. Peace Prize disqualified."
                    : "Not active. $8M to build. Profitable but dangerous.");
            btnArmsFact.setText(state.armsFactoryActive ? "Shut Down" : "Build Factory ($8M)");

            // Doomsday Vault
            if (state.doomsdayVaultBuilt) {
                vaultLine.setText("BUILT — Auto-restores food security if < 20. +5 legacy. Consumed on use.");
                btnVault.setEnabled(false);
                btnVault.setText("Vault Standing");
            } else {
                vaultLine.setText("Not built. $6M insurance against food crises.");
            }

            // Retirement Fund
            int years = state.retirementFundMonthsInvested / 12;
            retireLine.setText(state.retirementFundActive
                    ? "ACTIVE — $2M/mo. Invested " + state.retirementFundMonthsInvested + " months (" + years + " years = +" + (years * 3) + " legacy)."
                    : "Not active. Each year invested = +3 legacy score at game end."
                    + (state.retirementFundMonthsInvested > 0 ? " Accrued: " + years + " years." : ""));
            btnRetire.setText(state.retirementFundActive ? "Pause Contributions" : "Start Investing ($2M/mo)");

            // World Government
            if (state.worldGovernmentActive) {
                worldGovLine.setText("ACTIVE — +50 legacy, all relations >= 50, +$2M GDP/mo. United planet.");
                btnWorldGov.setEnabled(false);
                btnWorldGov.setText("World Unified");
            } else if (state.worldGovernmentAttempted) {
                worldGovLine.setText("Proposal failed. Cannot retry.");
                btnWorldGov.setEnabled(false);
            } else {
                worldGovLine.setText("Requires 15+ embassies (" + state.embassies.size() + ") and culture > 70 (" + state.culturalInfluence + ").");
                btnWorldGov.setEnabled(state.embassies.size() >= 15 && state.culturalInfluence > 70);
            }

            // Economic Union
            if (state.economicUnionActive) {
                econUnionLine.setText("ACTIVE — +5% GDP, free movement, shared defense. Full integration.");
                btnEconUnion.setEnabled(false);
                btnEconUnion.setText("Union Active");
            } else {
                econUnionLine.setText(state.tradeBloc != null ? "Upgrade trade bloc to full economic union. $8M." : "Need a trade bloc first.");
                btnEconUnion.setEnabled(state.tradeBloc != null && !state.economicUnionActive);
            }

            // Memoir
            if (state.memoirWritten) {
                int mBonus = state.achievements.size() * 2 + state.month / 12;
                memoirLine.setText("PUBLISHED — Legacy bonus: +" + mBonus);
                btnMemoir.setEnabled(false);
                btnMemoir.setText("Published");
            } else {
                memoirLine.setText("Available after month 60 (current: " + state.month + "). $1M. Legacy = achievements × 2 + years.");
                btnMemoir.setEnabled(state.month >= 60);
            }

            // Emergency Broadcast
            if (state.emergencyBroadcastBuilt) {
                broadcastLine.setText("BUILT — Disaster damage -25%. Early warning system active.");
                btnBroadcast.setEnabled(false);
                btnBroadcast.setText("System Active");
            } else {
                broadcastLine.setText("$3M permanent. Stacks with Disaster Relief + Reserve Corps.");
            }

            // Mega Summit
            if (state.megaSummitHeld) {
                megaSummitLine.setText("HELD — Historic summit. Relations, culture, approval, tourism all boosted.");
                btnMegaSummit.setEnabled(false);
                btnMegaSummit.setText("Summit Held");
            } else {
                megaSummitLine.setText("Requires 10+ embassies (" + state.embassies.size() + "). $15M once-per-game diplomatic triumph.");
                btnMegaSummit.setEnabled(state.embassies.size() >= 10);
            }

            // Space Colony
            if (state.spaceColonyProducing) {
                colonyLine.setText("OPERATIONAL — +$5M/mo, +50 legacy, +2 culture/mo. Humanity among the stars.");
                btnColony.setEnabled(false);
                btnColony.setText("Colony Active");
            } else if (state.spaceColonyLaunched) {
                colonyLine.setText("Under construction... " + (state.spaceColonyCompleteMonth - state.month) + " months remaining.");
                btnColony.setEnabled(false);
            } else {
                colonyLine.setText("Requires asteroid mining. $25M, 24-month build → $5M/mo + +50 legacy.");
                btnColony.setEnabled(state.asteroidMiningProducing);
            }

            // Nuclear Disarmament
            if (state.nukeDisarmamentSigned) {
                disarmLine.setText("SIGNED — All nukes destroyed. Doomsday → 2. +30 legacy. World at peace.");
                btnDisarm.setEnabled(false);
                btnDisarm.setText("Treaty Signed");
            } else {
                disarmLine.setText("Requires 5+ nukes (" + state.nukes + ") and all nations rel > 40.");
                btnDisarm.setEnabled(state.nukes >= 5);
            }

            // Global Health
            if (state.globalHealthActive) {
                globalHealthLine.setText("ACTIVE — $2M/mo. +relations, +culture, +10 legacy.");
                btnGlobalHealth.setText("Disband");
            } else {
                globalHealthLine.setText("Needs Pandemic Prep 3 (" + state.pandemicPrepLevel + ") + Healthcare 80+ (" + state.healthcareRating + ").");
                btnGlobalHealth.setText("Launch ($2M/mo)");
                btnGlobalHealth.setEnabled(state.pandemicPrepLevel >= 3 && state.healthcareRating >= 80);
            }

            // Time Capsule
            capsuleLine.setText("Capsules buried: " + state.timeCapsuleCount + " / 3  •  +" + (state.timeCapsuleCount * 3) + " legacy.");
            btnCapsule.setEnabled(state.timeCapsuleCount < 3);

            // Amnesty
            if (state.amnestyGranted) {
                amnestyLine.setText("GRANTED — +15 liberties, +8 democratic relations, +5 legacy.");
                btnAmnesty.setEnabled(false);
                btnAmnesty.setText("Amnesty Granted");
            } else {
                amnestyLine.setText("$2M once per game. Frees prisoners, boosts liberties + relations. Hardliners angry.");
            }

            // Terraform
            if (state.terraformComplete) {
                terraformLine.setText("COMPLETE — +$8M/mo, +100 legacy, +5 culture/mo. Humanity terraformed a world.");
                btnTerraform.setEnabled(false);
                btnTerraform.setText("Terraformed");
            } else if (state.terraformLaunched) {
                terraformLine.setText("Under construction... " + (state.terraformCompleteMonth - state.month) + " months remaining.");
                btnTerraform.setEnabled(false);
            } else {
                terraformLine.setText("Requires space colony. $50M, 36mo → $8M/mo + +100 legacy. The ultimate project.");
                btnTerraform.setEnabled(state.spaceColonyProducing);
            }

            // Disaster Fund
            dFundLine.setText(state.disasterFundFilled
                    ? "FILLED — Next disaster auto-resolved. Fund consumed on use."
                    : "Empty. $5M to fill. Covers one natural disaster automatically.");
            btnDFund.setEnabled(!state.disasterFundFilled);

            // Cultural Revolution
            if (state.culturalRevolutionAttempted) {
                cultRevLine.setText("Already attempted (once per game).");
                btnCultRev.setEnabled(false);
            } else {
                cultRevLine.setText("50/50 gambit. Success: +30 culture, +10 approval. Failure: -20 approval + rebellion.");
            }

            // Referendum
            boolean refReady = state.month - state.lastReferendumMonth >= 24;
            referendumLine.setText(refReady
                    ? "Ready. If approval > 50: +8 mandate. If < 50: -8 rejection. Always +5 liberties."
                    : "Cooldown: " + (24 - (state.month - state.lastReferendumMonth)) + " months.");
            btnReferendum.setEnabled(refReady);

            // Doomsday Override
            if (state.doomsdayOverrideUsed) {
                doomOverLine.setText("Already used (once per game).");
                btnDoomOver.setEnabled(false);
            } else {
                doomOverLine.setText("Clock: " + state.doomsdayClock + "/12. $20M to reset to 4 + +10 relations. Needs clock >= 10.");
                btnDoomOver.setEnabled(state.doomsdayClock >= 10);
            }

            // Debt Jubilee
            if (state.debtJubileeUsed) {
                jubileeLine.setText("USED — All debt forgiven. No loans until month " + state.jubileeNoLoanUntilMonth + ".");
                btnJubilee.setEnabled(false);
            } else {
                jubileeLine.setText("Debt: " + Money.format(state.nationalDebt) + ". Wipe it all — but credit tanks and no loans for 24mo.");
                btnJubilee.setEnabled(state.nationalDebt > 0);
            }

            // AI Lab
            if (state.aiLabBuilt) {
                aiLabLine.setText("BUILT — +$2M/mo AI industry, +1 edu/mo. Workers displaced.");
                btnAiLab.setEnabled(false);
                btnAiLab.setText("Lab Built");
            } else {
                boolean hasAi = state.player().researched.contains("ai");
                aiLabLine.setText("Requires AI tech " + (hasAi ? "(researched)" : "(not researched)") + ". $10M. +$2M/mo + education.");
                btnAiLab.setEnabled(hasAi);
            }

            // Coalition
            int oppPower = 0;
            for (com.millenium.presidentsim.domain.model.PoliticalParty pp : state.parties) oppPower += pp.power;
            if (state.coalitionActive) {
                coalitionLine.setText("ACTIVE — +2 approval/mo, $500K/mo cost. Stability through compromise.");
                btnCoalition.setText("Dissolve Coalition");
            } else {
                coalitionLine.setText("Opposition power: " + oppPower + "% (need >50% to form coalition).");
                btnCoalition.setText("Form Coalition");
                btnCoalition.setEnabled(oppPower >= 50);
            }

            // Strategic Reserve
            reserveFundLine.setText("Reserve: " + Money.format(state.strategicReserve) + ". Auto-deploys during recession/war.");
            btnReserveFund.setEnabled(true);

            // Science Prize
            sciPrizeLine.setText(state.sciencePrizeActive
                    ? "ACTIVE — $250K/mo. 40% annual breakthrough chance (+5 education)."
                    : "Not active. $3M to endow. Recurring research breakthroughs.");
            btnSciPrize.setText(state.sciencePrizeActive ? "Discontinue" : "Endow Prize ($3M)");

            // Diaspora Bonds
            if (state.diasporaBondDebt > 0) {
                diasporaBondLine.setText("Repaying: " + Money.format(state.diasporaBondDebt) + " over " + state.diasporaBondMonths + " months.");
                btnDiasporaBond.setEnabled(false);
            } else {
                diasporaBondLine.setText("Diaspora: " + (state.diasporaSize / 1000) + "K. Sell bonds for $4M (cheaper than loans).");
                btnDiasporaBond.setEnabled(state.diasporaSize >= 100_000);
            }

            // Mourning
            boolean mournReady = state.month - state.lastMourningMonth >= 12;
            mourningLine.setText(mournReady ? "Declare mourning for +5 approval, +3 relations sympathy." : "Cooldown: " + (12 - (state.month - state.lastMourningMonth)) + "mo.");
            btnMourning.setEnabled(mournReady);

            // Transport
            transportLine.setText("Level: " + state.transportLevel + " / 3"
                    + (state.transportLevel > 0 ? "  •  +$" + (state.transportLevel * 300) + "K GDP/mo, +caravan income" : ""));
            btnTransport2.setEnabled(state.transportLevel < 3);
            btnTransport2.setText(state.transportLevel >= 3 ? "Max Level" : "Upgrade Network ($5M)");

            // Strategic Reserve
            if (state.strategicReserveBuilt) {
                reserveLine2.setText("Reserve: " + state.reserveBarrels + "/100 barrels. Auto-releases when energy < 30.");
                btnReserve2.setEnabled(false);
                btnReserve2.setText("Reserve Operational");
            } else {
                reserveLine2.setText("Not built. $6M to cushion future energy crises.");
            }

            // Immigration
            immigrationLine.setText("Current: " + state.immigrationPolicy.label + "  •  " + state.immigrationPolicy.description);
            int immId = state.immigrationPolicy == com.millenium.presidentsim.domain.model.ImmigrationPolicy.OPEN ? R.id.immOpen
                    : state.immigrationPolicy == com.millenium.presidentsim.domain.model.ImmigrationPolicy.CLOSED ? R.id.immClosed : R.id.immBalanced;
            if (immigrationGroup.getCheckedRadioButtonId() != immId) {
                immigrationGroup.setOnCheckedChangeListener(null);
                immigrationGroup.check(immId);
                immigrationGroup.setOnCheckedChangeListener((g, id) -> {
                    com.millenium.presidentsim.domain.model.ImmigrationPolicy pol;
                    if (id == R.id.immOpen) pol = com.millenium.presidentsim.domain.model.ImmigrationPolicy.OPEN;
                    else if (id == R.id.immClosed) pol = com.millenium.presidentsim.domain.model.ImmigrationPolicy.CLOSED;
                    else pol = com.millenium.presidentsim.domain.model.ImmigrationPolicy.BALANCED;
                    vm.setImmigrationPolicy(pol);
                });
            }

            // Wages
            wagesLine.setText("Level: " + (state.publicWageLevel == 1 ? "Low (+$500K/mo, strike risk)" : state.publicWageLevel == 3 ? "High ($1.5M/mo, workers happy)" : "Standard"));
            int wageId = state.publicWageLevel == 1 ? R.id.wageLow : state.publicWageLevel == 3 ? R.id.wageHigh : R.id.wageStd;
            if (wagesGroup.getCheckedRadioButtonId() != wageId) {
                wagesGroup.setOnCheckedChangeListener(null);
                wagesGroup.check(wageId);
                wagesGroup.setOnCheckedChangeListener((g, id) -> vm.setPublicWages(id == R.id.wageLow ? 1 : id == R.id.wageHigh ? 3 : 2));
            }

            // Carbon
            boolean carbonReady = state.pollution < 30 && state.climateAccordSigned && state.month - state.lastCarbonSaleMonth >= 6;
            carbonLine.setText(state.climateAccordSigned
                    ? "Pollution " + state.pollution + " (need <30). " + (carbonReady ? "Credits ready to sell!" : "")
                    : "Requires Climate Accord membership.");
            btnCarbon.setEnabled(carbonReady);
        });
    }
}
