package com.example.data.shopify

import com.example.data.model.EquipmentCategory
import com.example.data.model.FaultDiagramComponent

enum class DiagramSystemType(
    val titleEn: String,
    val titleAr: String,
    val category: EquipmentCategory,
    val manufacturers: List<String>,
    val commonCodes: List<String>
) {
    VRV_VRF(
        titleEn = "VRV / VRF",
        titleAr = "أنظمة VRV / VRF",
        category = EquipmentCategory.VRV_VRF,
        manufacturers = listOf("Daikin", "Mitsubishi Electric", "Samsung", "Carrier", "York", "Trane"),
        commonCodes = listOf("E3", "E4", "U0", "U4", "A3", "A6", "L5")
    ),
    AIR_COOLED_CHILLER(
        titleEn = "Air-cooled chiller",
        titleAr = "تشيلر مبرد بالهواء",
        category = EquipmentCategory.AIR_COOLED_CHILLERS,
        manufacturers = listOf("Carrier", "Trane", "York", "Daikin", "Lennox"),
        commonCodes = listOf("A01", "E42", "HP1", "LP1", "F05", "P02")
    ),
    WATER_COOLED_CHILLER(
        titleEn = "Water-cooled chiller",
        titleAr = "تشيلر مبرد بالماء",
        category = EquipmentCategory.WATER_COOLED_CHILLERS,
        manufacturers = listOf("York", "Carrier", "Trane", "Daikin"),
        commonCodes = listOf("LCWT", "FLW", "HP2", "OIL", "VSD")
    ),
    REFRIGERATION(
        titleEn = "Refrigeration",
        titleAr = "أنظمة التبريد",
        category = EquipmentCategory.REFRIGERATION,
        manufacturers = listOf("Danfoss", "Copeland", "Bitzer", "Honeywell"),
        commonCodes = listOf("HP", "LP", "DF", "E01", "OL")
    ),
    AHU_FAHU_FCU(
        titleEn = "AHU / FAHU / FCU",
        titleAr = "وحدات AHU / FAHU / FCU",
        category = EquipmentCategory.AHU_FAHU_FCU,
        manufacturers = listOf("Honeywell", "Belimo", "Siemens", "Johnson Controls", "Daikin", "Carrier"),
        commonCodes = listOf("AF1", "CHW", "DMP", "FLT", "VFD")
    ),
    DX_PACKAGED(
        titleEn = "DX / Packaged",
        titleAr = "وحدات DX والمدمجة",
        category = EquipmentCategory.PACKAGED_ROOFTOP,
        manufacturers = listOf("Carrier", "Trane", "York", "Copeland", "Lennox", "Samsung"),
        commonCodes = listOf("E1", "E2", "HP", "LP", "C04")
    );

    fun label(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
}

data class FaultHighlightMapping(
    val codeLabel: String,
    val faultSummary: String,
    val redMarkers: Set<Int>,
    val orangeMarkers: Set<Int>
)

/**
 * Complete catalog of Energia Cooling's 6 interactive HVAC system diagrams and fault-code
 * highlight maps matching energiacooling.store's Fault-to-Part AI Workbench.
 */
object EquipmentDiagramCatalog {

    fun componentsFor(system: DiagramSystemType): List<FaultDiagramComponent> = when (system) {
        DiagramSystemType.VRV_VRF -> vrvComponents
        DiagramSystemType.AIR_COOLED_CHILLER -> airChillerComponents
        DiagramSystemType.WATER_COOLED_CHILLER -> waterChillerComponents
        DiagramSystemType.REFRIGERATION -> refrigerationComponents
        DiagramSystemType.AHU_FAHU_FCU -> ahuComponents
        DiagramSystemType.DX_PACKAGED -> dxPackagedComponents
    }

    fun resolveHighlights(system: DiagramSystemType, rawFault: String): FaultHighlightMapping? {
        val q = rawFault.trim().uppercase()
        if (q.isBlank()) return null

        return when (system) {
            DiagramSystemType.VRV_VRF -> when {
                "E3" in q || "HIGH PRESS" in q || "HPS" in q -> FaultHighlightMapping(
                    codeLabel = "E3",
                    faultSummary = "High-pressure switch actuation — inspect condenser airflow, HP switch/sensor, stop valves, and outdoor EEV.",
                    redMarkers = setOf(3, 4, 6, 7),
                    orangeMarkers = setOf(8, 12, 14)
                )
                "E4" in q || "LOW PRESS" in q || "LPS" in q -> FaultHighlightMapping(
                    codeLabel = "E4",
                    faultSummary = "Low-pressure protection — check LP sensor, outdoor/indoor EEV, accumulator, and refrigerant flow restrictions.",
                    redMarkers = setOf(9, 8, 10),
                    orangeMarkers = setOf(14, 16, 18)
                )
                "U0" in q || "SHORTAGE" in q || "CHARGE" in q -> FaultHighlightMapping(
                    codeLabel = "U0",
                    faultSummary = "Refrigerant shortage or expansion restriction — check thermistors, EEVs, LP sensor, and stop valves.",
                    redMarkers = setOf(8, 9, 11, 16),
                    orangeMarkers = setOf(10, 14, 17)
                )
                "U4" in q || "COMM" in q || "TRANSMISSION" in q -> FaultHighlightMapping(
                    codeLabel = "U4",
                    faultSummary = "Indoor-outdoor transmission fault — check F1/F2 wiring, outdoor main PCB, indoor PCB, and remote controller.",
                    redMarkers = setOf(12, 20, 22, 23),
                    orangeMarkers = setOf(13)
                )
                "A3" in q || "DRAIN" in q || "FLOAT" in q -> FaultHighlightMapping(
                    codeLabel = "A3",
                    faultSummary = "Drain water level abnormality — inspect indoor drain pump, float switch circuit, and indoor PCB.",
                    redMarkers = setOf(21, 20),
                    orangeMarkers = setOf(18)
                )
                "A6" in q || "INDOOR FAN" in q || "BLOWER" in q -> FaultHighlightMapping(
                    codeLabel = "A6",
                    faultSummary = "Indoor fan motor lock or overload — check indoor fan motor windings, capacitor/drive, and indoor PCB.",
                    redMarkers = setOf(19, 20),
                    orangeMarkers = setOf(18)
                )
                "L5" in q || "INVERTER" in q || "OVERCURRENT" in q -> FaultHighlightMapping(
                    codeLabel = "L5",
                    faultSummary = "Inverter instantaneous overcurrent — measure compressor windings & insulation before checking Inverter PCB.",
                    redMarkers = setOf(1, 13),
                    orangeMarkers = setOf(12, 3, 4)
                )
                else -> FaultHighlightMapping(
                    codeLabel = q.take(12),
                    faultSummary = "Possible fault-related areas highlighted based on symptom. Confirm unit nameplate and exact fault manual.",
                    redMarkers = setOf(1, 4, 12),
                    orangeMarkers = setOf(8, 11, 13)
                )
            }

            DiagramSystemType.AIR_COOLED_CHILLER -> when {
                "A01" in q || "E42" in q || "HP" in q -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "High discharge pressure circuit protection — check condenser fans, coil fouling, HP transducer, and liquid solenoid.",
                    redMarkers = setOf(1, 2, 3, 4),
                    orangeMarkers = setOf(5, 8)
                )
                "LP" in q || "P02" in q -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "Low suction pressure / EXV restriction — check EXV, filter drier, LP transducer, and evaporator chilled-water flow.",
                    redMarkers = setOf(5, 6, 7),
                    orangeMarkers = setOf(4, 9)
                )
                "F05" in q || "FLOW" in q -> FaultHighlightMapping(
                    codeLabel = "F05",
                    faultSummary = "Evaporator chilled-water flow alarm — verify flow switch, strainer ΔP, and chilled water pump.",
                    redMarkers = setOf(7, 9),
                    orangeMarkers = setOf(8)
                )
                else -> FaultHighlightMapping(
                    codeLabel = q.take(10),
                    faultSummary = "Chiller fault candidate areas highlighted. Verify Pro-Dialog / PLC alarm history on site.",
                    redMarkers = setOf(3, 4, 8),
                    orangeMarkers = setOf(1, 5, 7)
                )
            }

            DiagramSystemType.WATER_COOLED_CHILLER -> when {
                "LCWT" in q || "FLW" in q || "FLOW" in q -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "Low leaving chilled water temp / evaporator flow trip — inspect flow switch, NTC sensor, and chilled water pump.",
                    redMarkers = setOf(5, 6, 7),
                    orangeMarkers = setOf(4, 9)
                )
                "HP" in q -> FaultHighlightMapping(
                    codeLabel = "HP2",
                    faultSummary = "High condenser pressure — check cooling tower water flow, condenser tube fouling, and HP transducer.",
                    redMarkers = setOf(2, 3, 8),
                    orangeMarkers = setOf(1, 9)
                )
                "OIL" in q -> FaultHighlightMapping(
                    codeLabel = "OIL",
                    faultSummary = "Oil differential pressure / heater fault — inspect oil separator, oil filter/pump, and compressor.",
                    redMarkers = setOf(1, 10),
                    orangeMarkers = setOf(9)
                )
                else -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "VSD / main controller candidate areas highlighted. Verify exact chiller serial before ordering.",
                    redMarkers = setOf(1, 9),
                    orangeMarkers = setOf(3, 6)
                )
            }

            DiagramSystemType.REFRIGERATION -> when {
                "HP" in q -> FaultHighlightMapping(
                    codeLabel = "HP",
                    faultSummary = "High-pressure cutout — inspect condenser fan, coil cleanliness, and KP15 dual pressure switch.",
                    redMarkers = setOf(2, 3, 8),
                    orangeMarkers = setOf(1, 4)
                )
                "LP" in q -> FaultHighlightMapping(
                    codeLabel = "LP",
                    faultSummary = "Low suction cutout — inspect liquid solenoid valve, TXV/EEV, filter drier, and evaporator icing.",
                    redMarkers = setOf(5, 6, 8),
                    orangeMarkers = setOf(4, 7)
                )
                "DF" in q || "DEFROST" in q -> FaultHighlightMapping(
                    codeLabel = "DF",
                    faultSummary = "Defrost termination / coil frost fault — check defrost heater, coil sensor, and controller.",
                    redMarkers = setOf(7, 9),
                    orangeMarkers = setOf(6)
                )
                else -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "Compressor overload or control alert — verify motor amps, contactor, and pressure switches.",
                    redMarkers = setOf(1, 8, 9),
                    orangeMarkers = setOf(5, 6)
                )
            }

            DiagramSystemType.AHU_FAHU_FCU -> when {
                "DMP" in q || "DAMPER" in q -> FaultHighlightMapping(
                    codeLabel = "DMP",
                    faultSummary = "Fresh air / mixing damper actuator fault — check 24V actuator linkage, feedback signal, and BMS output.",
                    redMarkers = setOf(1, 7),
                    orangeMarkers = setOf(6)
                )
                "CHW" in q || "VALVE" in q -> FaultHighlightMapping(
                    codeLabel = "CHW",
                    faultSummary = "Cooling coil temperature deviation — check 2-way motorized chilled-water valve, actuator, and supply sensor.",
                    redMarkers = setOf(3, 4, 6),
                    orangeMarkers = setOf(7)
                )
                "FLT" in q || "FILTER" in q -> FaultHighlightMapping(
                    codeLabel = "FLT",
                    faultSummary = "Dirty filter differential pressure switch alarm — check filter media and DPS tubing.",
                    redMarkers = setOf(2, 6),
                    orangeMarkers = setOf(5)
                )
                else -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "Airflow / supply fan VFD fault — check fan motor, belts, VFD drive, and airflow switch.",
                    redMarkers = setOf(5, 7, 8),
                    orangeMarkers = setOf(1, 2)
                )
            }

            DiagramSystemType.DX_PACKAGED -> when {
                "HP" in q || "E1" in q -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "High-pressure protection — check condenser coil/fan motor, HP switch, and refrigerant charge.",
                    redMarkers = setOf(2, 3, 7),
                    orangeMarkers = setOf(1, 4)
                )
                "LP" in q || "E2" in q -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "Low-pressure / freeze protection — check TXV/EEV, filter drier, evaporator blower, and indoor air filter.",
                    redMarkers = setOf(4, 5, 6),
                    orangeMarkers = setOf(7, 8)
                )
                else -> FaultHighlightMapping(
                    codeLabel = q.take(8),
                    faultSummary = "Compressor / control board alert — inspect scroll compressor windings, contactor, and main control PCB.",
                    redMarkers = setOf(1, 8),
                    orangeMarkers = setOf(3, 7)
                )
            }
        }
    }

    // =========================================================================
    // 1. VRV / VRF — Exact 23 components aligned to img_diagram_vrv_vrf.png
    // =========================================================================
    private val vrvComponents = listOf(
        FaultDiagramComponent(1, 0.048f, 0.608f, "Inverter compressor", "ضاغط الانفرتر", "Outdoor unit lower-left compartment", "Variable-speed refrigerant compression adapting capacity to indoor unit demand.", "Winding short, locked rotor, or overload can trigger L5 / E3 protection.", "Measure phase-to-phase resistance and Megger insulation (>10 MΩ) before replacement.", "ZR21K5E", listOf("Confirm exact VRV model & voltage suffix")),
        FaultDiagramComponent(2, 0.066f, 0.412f, "Oil separator", "فاصل الزيت", "Outdoor unit discharge line", "Separates entrained lubricating oil from hot discharge gas and returns it to compressor.", "Blocked oil return capillary causes low oil protection or discharge superheat alarms.", "Verify oil return solenoid operation and inspect return line temperature.", null, listOf("Confirm VRV outdoor series")),
        FaultDiagramComponent(3, 0.048f, 0.335f, "High-pressure switch (HPS)", "مفتاح الضغط العالي (HPS)", "Outdoor discharge manifold", "Hardwired mechanical safety cutout opening at maximum condensing pressure.", "Actuates E3 fault when discharge pressure exceeds cutout threshold or switch contacts fail open.", "Check continuity across HPS terminals with pressure within normal operating range.", "060-124166", listOf("Confirm cutout bar rating on nameplate")),
        FaultDiagramComponent(4, 0.146f, 0.312f, "High-pressure sensor (transducer)", "حساس الضغط العالي", "Outdoor high-side discharge header", "Measures continuous discharge pressure for inverter frequency and fan staging.", "Signal drift or open circuit causes erratic staging or false E3 / HP trips.", "Compare controller pressure reading against calibrated manifold gauge.", "00PPG000012000", listOf("Verify 5VDC transducer connector & range")),
        FaultDiagramComponent(5, 0.184f, 0.312f, "4-way reversing valve", "صمام عكس الدورة رباعي الاتجاه", "Outdoor unit upper-center manifold", "Switches refrigerant flow path between cooling and heat-pump heating modes.", "Stuck slide or failed coil causes discharge-to-suction bypass and low capacity.", "Measure solenoid coil resistance and check ΔT across all four ports.", null, listOf("Confirm coil voltage & pipe sizing")),
        FaultDiagramComponent(6, 0.070f, 0.158f, "Outdoor heat exchanger (coil)", "المبادل الحراري الخارجي", "Outdoor unit upper chassis", "Rejects heat to outdoor ambient air during cooling mode.", "Fouled fins or restricted circuits raise condensing pressure and trigger E3.", "Inspect fin cleanliness and measure subcooling across coil outlet.", null, listOf("Unit-specific assembly")),
        FaultDiagramComponent(7, 0.248f, 0.092f, "Outdoor fan motor and propeller fan (blades)", "محرك ومروحة الوحدة الخارجية", "Outdoor unit top discharge shroud", "Draws ambient air across the outdoor condenser coil.", "Failed DC fan motor or driver causes immediate high-pressure E3 trips.", "Inspect shaft bearings, DC bus supply, and fan inverter feedback.", null, listOf("Confirm shaft dimensions & motor wattage")),
        FaultDiagramComponent(8, 0.428f, 0.448f, "Outdoor electronic expansion valve (EEV)", "صمام التمدد الإلكتروني الخارجي", "Outdoor liquid line branch", "Modulates refrigerant flow and subcooling heat exchanger circuits.", "Stuck valve or open stepper coil causes E4 / U0 low-pressure or superheat faults.", "Measure resistance across stepper coil windings and verify initialization clicks.", "032F1206", listOf("Confirm valve body & coil part number")),
        FaultDiagramComponent(9, 0.252f, 0.388f, "Low-pressure sensor (transducer)", "حساس الضغط المنخفض", "Outdoor suction header above accumulator", "Monitors suction pressure for capacity control and low-pressure protection.", "Failed transducer causes E4 or U0 low-pressure shutdowns.", "Compare suction sensor reading against suction service-port gauge.", null, listOf("Confirm sensor range & harness plug")),
        FaultDiagramComponent(10, 0.246f, 0.510f, "Accumulator", "مجمع السائل (Accumulator)", "Outdoor suction line before compressor", "Prevents liquid refrigerant slugging from entering the inverter compressor.", "Clogged oil bleed orifice or damaged strainer affects suction pressure and oil return.", "Check suction superheat and frost line across accumulator body.", null, listOf("Model-specific vessel")),
        FaultDiagramComponent(11, 0.118f, 0.534f, "Outdoor thermistors (discharge, suction, coil, outdoor air)", "حساسات الحرارة الخارجية (ثيرمستور)", "Discharge pipe, suction line & coil", "Reports temperatures (Td, Ts, Tc, Ta) to main PCB for superheat and protection.", "Out-of-range thermistor triggers U0, discharge overheat, or defrost errors.", "Measure resistance vs. temperature chart for OEM NTC thermistor.", "002475J", listOf("Daikin VRV III / VRV IV (confirm clip & length)")),
        FaultDiagramComponent(12, 0.280f, 0.692f, "Outdoor main control PCB", "لوحة التحكم الرئيسية الخارجية", "Outdoor electrical box (left)", "Orchestrates compressor staging, EEVs, sensors, and F1/F2 network communication.", "Damaged communication circuit or power stage triggers U4 or sensor faults.", "Check status LEDs, DC supply rails, and F1/F2 voltage before replacing.", "0402073J", listOf("Daikin RXYQ12T–18T (confirm PCB suffix)")),
        FaultDiagramComponent(13, 0.422f, 0.692f, "Inverter PCB (compressor / fan drive)", "لوحة الانفرتر للضاغط والمروحة", "Outdoor electrical box (right)", "Converts DC bus power into variable-frequency 3-phase drive for compressor.", "Shorted IPM module or gate drive fault triggers L5 instantaneous overcurrent.", "Isolate mains, verify DC bus <10V, and diode-test P/N to U-V-W terminals.", "0402073J", listOf("Daikin RXYQ12T–18T")),
        FaultDiagramComponent(14, 0.446f, 0.338f, "Stop valves (liquid and gas)", "صمامات الإغلاق (سائل وغاز)", "Outdoor unit field-piping interface", "Service isolation valves connecting outdoor unit to field refrigerant piping.", "Partially closed valve causes E3 high pressure or E4/U0 low pressure.", "Confirm both liquid and gas stop valves are fully back-seated open.", null, listOf("Confirm flare/braze connection size")),
        FaultDiagramComponent(15, 0.606f, 0.682f, "Refnet branch joints", "وصلات التوزيع (Refnet)", "Field refrigerant piping network", "Distributes liquid and gas lines evenly to multiple indoor units.", "Improper brazing restriction or wrong orientation creates uneven flow and U0 faults.", "Inspect line temperatures before and after branch joint.", null, listOf("Confirm pipe diameters & kit code")),
        FaultDiagramComponent(16, 0.728f, 0.236f, "Indoor electronic expansion valve (EEV)", "صمام التمدد الإلكتروني الداخلي", "Indoor unit liquid inlet", "Controls superheat across each individual indoor evaporator coil.", "Stuck closed or leaking EEV causes poor cooling, icing, or U0/E4 alerts.", "Test stepper coil windings and listen for reset step on power-up.", null, listOf("Confirm indoor unit model nameplate")),
        FaultDiagramComponent(17, 0.772f, 0.148f, "Indoor thermistors (air & coil)", "حساسات الحرارة الداخلية", "Indoor return air & coil pipe", "Monitors room return air and evaporator liquid/gas coil temperatures.", "Drifted coil sensor causes erratic EEV modulation or freeze protection trips.", "Check thermistor resistance against OEM table at known ambient temp.", "002475J", listOf("Confirm connector color & lead length")),
        FaultDiagramComponent(18, 0.916f, 0.144f, "Indoor coil (evaporator)", "ملف التبريد الداخلي (المبخر)", "Indoor cassette / ducted / wall chassis", "Absorbs room heat into low-pressure expanding refrigerant.", "Dirty coil or restricted airflow causes icing, condensate overflow (A3), or low suction.", "Inspect coil face, filters, and condensate pan drainage.", null, listOf("Model-specific heat exchanger")),
        FaultDiagramComponent(19, 0.954f, 0.078f, "Indoor fan motor", "محرك المروحة الداخلية", "Indoor unit blower section", "Circulates conditioned room air through the evaporator coil.", "Seized bearings, hall-sensor fault, or drive failure triggers A6 fan lock error.", "Spin impeller by hand for drag and test motor hall-effect / winding voltages.", null, listOf("Confirm indoor model & motor RPM/voltage")),
        FaultDiagramComponent(20, 0.694f, 0.136f, "Indoor PCB", "اللوحة الإلكترونية الداخلية", "Indoor unit electrical box", "Controls indoor EEV, fan motor, drain pump, and F1/F2 communications.", "Blown fuse, relay failure, or comm fault triggers U4, A3, or A6 codes.", "Verify 230V supply, board fuse, and F1/F2 DC communication voltage.", null, listOf("Confirm indoor unit model & PCB code")),
        FaultDiagramComponent(21, 0.964f, 0.164f, "Drain pump", "مضخة تصريف المياه", "Indoor cassette / ducted drain pan", "Pumps condensate water out of indoor unit drain pan.", "Blocked impeller, stuck float switch, or failed pump triggers A3 drain alarm.", "Inspect float switch continuity, clear condensate line, and test pump voltage.", null, listOf("Confirm lift head & voltage")),
        FaultDiagramComponent(22, 0.764f, 0.854f, "Remote / central controller", "وحدة التحكم المركزية / الريموت", "Zone wall / BMS control room", "Provides setpoint control, scheduling, and fault code readout.", "Faulty controller bus interface or addressing conflict causes U4 errors.", "Verify P1/P2 or F1/F2 bus voltage and group address settings.", "00RWD68-BMS", listOf("Confirm protocol & series compatibility")),
        FaultDiagramComponent(23, 0.610f, 0.916f, "F1/F2 transmission wiring", "أسلاك الاتصال F1/F2", "Between outdoor & indoor units", "Low-voltage 2-wire non-polarized control bus linking all VRV units.", "Open wire, short circuit, or electromagnetic interference causes U4 transmission loss.", "Measure ~16VDC bus voltage and verify shielded 2-core cable continuity.", null, listOf("Standard shielded 2-core control cable"))
    )

    // =========================================================================
    // 2. AIR-COOLED CHILLER (9 numbered nodes)
    // =========================================================================
    private val airChillerComponents = listOf(
        FaultDiagramComponent(1, 0.30f, 0.16f, "Condenser fans & motors", "مراوح المكثف", "Top V-bank fan deck", "Rejects condenser heat to ambient UAE outdoor air.", "Failed fan motor or VFD spikes discharge pressure (A01 / E42 / HP1).", "Verify fan breakers, contactor contacts, and motor windings.", null, listOf("Carrier 30XA / Trane RTAF / York YLAA")),
        FaultDiagramComponent(2, 0.30f, 0.33f, "Air-cooled condenser coil", "ملف المكثف المبرد بالهواء", "Upper V-bank finned coil", "Condenses high-pressure hot discharge gas into subcooled liquid.", "Sand/dust fouling raises condensing pressure and trips HP protection.", "Measure ambient-to-condensing ΔT and clean coil fins.", null, listOf("Confirm coil circuit & coating")),
        FaultDiagramComponent(3, 0.16f, 0.60f, "Screw / scroll compressor", "ضاغط التشيلر", "Lower-left compressor bay", "Compresses low-pressure suction vapor to high-pressure discharge gas.", "Mechanical overload or high discharge temp locks out circuit.", "Check oil sight glass, slide valve solenoid, and motor insulation.", "001-4820-ZP120", listOf("Confirm exact chiller tonnage & voltage")),
        FaultDiagramComponent(4, 0.36f, 0.52f, "High-pressure transducer & switch", "حساس ومفتاح الضغط العالي", "Discharge piping header", "Monitors high-side condensing pressure and safety cutout.", "Drifted sensor reports false A01/HP1 trips.", "Compare controller reading against calibrated manifold gauge.", "00PPG000012000", listOf("Carrier 30XA / 30RB Series")),
        FaultDiagramComponent(5, 0.52f, 0.56f, "Liquid solenoid & EXV", "صمام السولينويد وصمام التمدد", "Liquid line entering evaporator", "Meters refrigerant into evaporator and isolates liquid during off cycle.", "Stuck solenoid or EXV causes LP1 / P02 suction alarms.", "Test solenoid coil ohms and EXV stepper drive signal.", "032F1206", listOf("Carrier 30XA / York YLAA")),
        FaultDiagramComponent(6, 0.52f, 0.72f, "Low-pressure transducer", "حساس الضغط المنخفض", "Evaporator suction header", "Monitors evaporating pressure and superheat control.", "Faulty transducer causes false low-pressure or freeze alarms.", "Verify 5VDC supply and signal voltage against suction gauge.", null, listOf("Confirm pressure range & connector")),
        FaultDiagramComponent(7, 0.70f, 0.64f, "Evaporator & water sensors", "المبخر وحساسات الماء", "Lower-right insulated barrel", "Cools building chilled water loop via evaporating refrigerant.", "Low water flow or drifted LWT thermistor triggers F05 / LP1.", "Check chilled-water ΔP across strainer and verify NTC sensor ohms.", "025-29139-001", listOf("Verify chiller barrel & sensor thread")),
        FaultDiagramComponent(8, 0.85f, 0.32f, "Main PLC / Pro-Dialog panel", "لوحة التحكم الرئيسية", "Right IP54 electrical enclosure", "Manages staging, safeties, and BMS Modbus/BACnet interface.", "Control relay or I/O board fault latches alarms.", "Inspect 24VAC control power, fuses, and safety chain continuity.", "00RWD68-BMS", listOf("Confirm controller model & firmware")),
        FaultDiagramComponent(9, 0.86f, 0.78f, "Chilled water flow switch & pump", "مفتاح التدفق ومضخة الماء المبرد", "Leaving chilled-water header", "Confirms required chilled-water GPM before compressor start.", "Stuck flow paddle or pump seal leak causes F05 flow lockout.", "Check pump suction/discharge gauges and flow switch continuity.", "0096511844", listOf("Grundfos CR 32 / CR 45 & paddle switches"))
    )

    // =========================================================================
    // 3. WATER-COOLED CHILLER (10 numbered nodes)
    // =========================================================================
    private val waterChillerComponents = listOf(
        FaultDiagramComponent(1, 0.22f, 0.34f, "Centrifugal / screw compressor", "ضاغط التشيلر المبرد بالماء", "Upper-left main deck", "Compresses refrigerant vapor from evaporator to water-cooled condenser.", "Surge, motor overload, or VSD trip shuts down compressor.", "Check motor winding temps, guide vane actuator, and vibration.", null, listOf("York YK / YVWA / Carrier 30XW")),
        FaultDiagramComponent(2, 0.54f, 0.26f, "Water-cooled condenser shell", "المكثف المبرد بالماء", "Upper-center heat exchanger shell", "Rejects refrigerant heat into cooling-tower condenser water loop.", "Tube scaling or low tower water flow causes HP2 high-pressure trips.", "Check condenser approach temperature and water-side ΔP.", null, listOf("Confirm tube spec")),
        FaultDiagramComponent(3, 0.54f, 0.12f, "Condenser HP transducer", "حساس ضغط المكثف", "Condenser shell top port", "Reports condensing pressure to chiller PLC.", "Drifted transducer triggers nuisance HP2 shutdown.", "Compare sensor readout against calibrated gauge.", "00PPG000012000", listOf("Carrier 30XW / York YVWA")),
        FaultDiagramComponent(4, 0.54f, 0.48f, "Electronic expansion valve (EXV)", "صمام التمدد الإلكتروني", "Between condenser and evaporator shells", "Controls liquid refrigerant level and evaporator approach.", "Stuck actuator starves or floods evaporator.", "Verify valve position feedback % and actuator motor current.", "032F1206", listOf("Confirm valve orifice & actuator")),
        FaultDiagramComponent(5, 0.54f, 0.68f, "Evaporator shell", "المبخر المبرد بالماء", "Lower-center insulated vessel", "Chills building supply water (typically 7°C leaving).", "Low flow or refrigerant starvation causes LCWT freeze protection.", "Verify entering/leaving water temps and refrigerant saturation.", null, listOf("Unit-specific vessel")),
        FaultDiagramComponent(6, 0.82f, 0.66f, "Chilled water flow switch & LWT sensor", "مفتاح التدفق وحساس الحرارة", "Evaporator leaving water nozzle", "Verifies minimum chilled-water velocity and freeze protection.", "Failed flow switch or NTC sensor triggers LCWT / FLW shutdown.", "Check NTC resistance curve and bleed air from waterbox.", "025-29139-001", listOf("York YK / YVWA")),
        FaultDiagramComponent(7, 0.82f, 0.82f, "Chilled water pump & seal", "مضخة المياه المبردة", "Primary chilled-water loop", "Circulates chilled water through evaporator tubes.", "Mechanical seal leak or airlock drops flow below cutout.", "Inspect seal housing for leaks and verify pump ΔP.", "0096511844", listOf("Grundfos CR 32 / CR 45")),
        FaultDiagramComponent(8, 0.84f, 0.26f, "Condenser water pump & tower loop", "مضخة مياه برج التبريد", "Condenser water header", "Supplies cooling-tower water across condenser tubes.", "Low condenser flow causes rapid HP2 discharge trips.", "Verify tower basin level, strainer ΔP, and valve positions.", "0096511844", listOf("Confirm pump model & seal size")),
        FaultDiagramComponent(9, 0.18f, 0.72f, "VSD & main PLC panel", "لوحة VSD والتحكم", "Lower-left electrical cabinet", "Controls variable-speed compressor drive and safety interlocks.", "VSD coolant/IGBT alert or sensor board fault halts operation.", "Inspect VSD fault log and cooling loop glycol level.", "00RWD68-BMS", listOf("Confirm chiller controller revision")),
        FaultDiagramComponent(10, 0.36f, 0.52f, "Oil separator & oil return system", "فاصل ونظام إرجاع الزيت", "Adjacent to compressor", "Maintains positive lubrication differential pressure.", "Clogged oil filter or pump fault triggers OIL safety trip.", "Check oil differential pressure and heater temperature.", null, listOf("Confirm oil filter cartridge P/N"))
    )

    // =========================================================================
    // 4. REFRIGERATION (9 numbered nodes)
    // =========================================================================
    private val refrigerationComponents = listOf(
        FaultDiagramComponent(1, 0.16f, 0.64f, "Refrigeration compressor", "ضاغط التبريد", "Condensing unit base", "Compresses cold room suction vapor to high-pressure discharge.", "High amps, thermal overload (OL), or worn valves stop cooling.", "Measure winding resistance, contactor contacts, and suction superheat.", "ZR21K5E", listOf("Copeland / Bitzer condensing units")),
        FaultDiagramComponent(2, 0.22f, 0.24f, "Condenser coil", "ملف المكثف", "Outdoor condensing unit", "Rejects cold-room heat to ambient air.", "Dusty fins spike discharge pressure and trip HP switch.", "Clean coil fins and verify condensing temperature.", null, listOf("Confirm unit model")),
        FaultDiagramComponent(3, 0.36f, 0.16f, "Condenser fan motor", "مروحة المكثف", "Condensing unit shroud", "Pulls air across condenser coil.", "Failed fan motor or capacitor triggers immediate HP trip.", "Test run capacitor μF and motor windings.", null, listOf("Confirm blade diameter & RPM")),
        FaultDiagramComponent(4, 0.44f, 0.46f, "Liquid receiver & filter drier", "خزان السائل والفلتر المجفف", "Condensing unit liquid line", "Stores liquid refrigerant and removes moisture/acid.", "Plugged filter drier creates flashing sight glass and LP trip.", "Check ΔT across filter drier inlet and outlet.", null, listOf("Confirm connection size")),
        FaultDiagramComponent(5, 0.56f, 0.58f, "Liquid line solenoid valve", "صمام سولينويد خط السائل", "Before expansion valve", "Shuts liquid flow during pump-down and defrost cycles.", "Burned coil or stuck plunger causes LP pump-down lockout.", "Verify 230V/24V coil voltage and coil continuity.", "032F1206", listOf("Danfoss EVR 6 (032F1206)")),
        FaultDiagramComponent(6, 0.68f, 0.58f, "Thermostatic / electronic expansion valve", "صمام التمدد (TXV / EEV)", "Cold room evaporator inlet", "Meters liquid refrigerant into cold-room evaporator.", "Lost sensing bulb charge or blocked orifice causes LP trip.", "Verify superheat and sensing bulb clamping.", null, listOf("Confirm refrigerant & orifice size")),
        FaultDiagramComponent(7, 0.82f, 0.36f, "Cold room evaporator & defrost heater", "مبخر غرفة التبريد وسخان إذابة الصقيع", "Inside cold room", "Absorbs heat from cold-room air; electric heater clears frost.", "Iced coil or burned defrost heater triggers DF or LP alarms.", "Check defrost heater amp draw and drain line heater.", null, listOf("Confirm heater wattage & length")),
        FaultDiagramComponent(8, 0.26f, 0.44f, "Dual high/low pressure switch (KP15)", "مفتاح الضغط المزدوج KP15", "Condensing unit panel", "Safety cutout for high discharge and low suction pressures.", "Trips HP/LP cutouts or requires manual reset after abnormal pressure.", "Verify cut-in/cut-out settings and contact continuity.", "060-124166", listOf("Danfoss KP 15 (060-124166)")),
        FaultDiagramComponent(9, 0.78f, 0.76f, "Cold room electronic controller", "وحدة تحكم غرفة التبريد", "Cold room entrance panel", "Manages room setpoint, defrost schedule, and fan delay.", "Failed sensor probe (E01) or stuck relay disrupts cooling/defrost.", "Check room/coil NTC probe readings and relay outputs.", "00RWD68-BMS", listOf("Confirm NTC/PTC probe type"))
    )

    // =========================================================================
    // 5. AHU / FAHU / FCU (8 numbered nodes)
    // =========================================================================
    private val ahuComponents = listOf(
        FaultDiagramComponent(1, 0.14f, 0.46f, "Fresh-air damper & actuator", "دامبر الهواء النقي والمشغل", "AHU intake plenum", "Modulates outdoor fresh-air intake volume via 0–10V / 24V signal.", "Stuck damper linkage or failed actuator triggers DMP or airflow alarm.", "Verify 24V power, 0–10V control signal, and blade rotation.", "M847A1080", listOf("Honeywell M847A1080 / Belimo LM24A-SR")),
        FaultDiagramComponent(2, 0.30f, 0.46f, "Pre-filter / bag filter bank & DPS", "مجموعة الفلاتر ومفتاح فرق الضغط", "Upstream of cooling coil", "Captures airborne dust; DPS monitors filter pressure drop.", "Loaded filter or blocked DPS tubing triggers FLT alarm.", "Inspect filter media and test differential pressure switch.", null, listOf("Confirm filter frame dimensions")),
        FaultDiagramComponent(3, 0.48f, 0.46f, "Chilled water cooling coil", "ملف التبريد بالماء المبرد", "Center AHU thermal section", "Cools and dehumidifies supply airstream.", "Air-locked coil or fouled fins reduce cooling capacity (CHW).", "Bleed air vent and measure air-on / air-off ΔT.", null, listOf("Confirm coil rows & circuiting")),
        FaultDiagramComponent(4, 0.48f, 0.76f, "Motorized chilled-water control valve", "صمام المياه المبردة بمحرك", "Cooling coil water return header", "Modulates chilled water flow to hold supply-air temperature setpoint.", "Stuck valve actuator causes warm supply air or overcooling (CHW).", "Verify actuator stroke, 0–10V command, and valve Kvs.", "00V4043H1056", listOf("Honeywell V4043 / Belimo 2-way valves")),
        FaultDiagramComponent(5, 0.68f, 0.46f, "Supply fan & motor / plug fan", "مروحة الإمداد والمحرك", "Discharge blower section", "Delivers conditioned air into building ductwork.", "Broken belt, worn bearings, or motor trip causes AF1 airflow fault.", "Inspect belts/sheaves, fan rotation, and motor current.", null, listOf("Confirm motor kW, frame & RPM")),
        FaultDiagramComponent(6, 0.86f, 0.46f, "Supply air temperature & duct sensors", "حساسات حرارة وتدفق الدكت", "Supply air discharge duct", "Measures supply temp, humidity, and static pressure for BMS control.", "Drifted sensor causes erratic valve modulation or false AF1/CHW alarms.", "Compare sensor readout against handheld psychrometer.", "002475J", listOf("Confirm sensor element type")),
        FaultDiagramComponent(7, 0.68f, 0.78f, "BMS / DDC AHU controller", "وحدة تحكم BMS / DDC", "Side-mounted AHU DDC panel", "Coordinates damper, cooling valve, fan speed, and safety interlocks.", "Faulty analog output or offline controller disrupts AHU sequence.", "Verify 24VAC supply, output signals, and BACnet/Modbus link.", "00RWD68-BMS", listOf("Siemens RWD68 / Honeywell DDC")),
        FaultDiagramComponent(8, 0.86f, 0.78f, "Supply fan VFD drive", "مغير السرعة (VFD)", "AHU electrical power panel", "Controls supply fan frequency based on duct static pressure.", "Overcurrent, phase loss, or thermal trip raises VFD / AF1 alarm.", "Read VFD fault code history and check incoming 3-phase voltage.", null, listOf("Confirm kW rating & 400V 3-phase"))
    )

    // =========================================================================
    // 6. DX / PACKAGED & ROOFTOP (8 numbered nodes)
    // =========================================================================
    private val dxPackagedComponents = listOf(
        FaultDiagramComponent(1, 0.20f, 0.64f, "Scroll compressor", "ضاغط السكرول", "Outdoor / packaged compressor section", "Compresses refrigerant vapor for DX cooling circuit.", "Internal thermal overload or grounded winding trips C04 / breaker.", "Test winding resistance, run capacitor/contactor, and amp draw.", "001-4820-ZP120", listOf("Copeland ZP120KCE / ZR21K5E")),
        FaultDiagramComponent(2, 0.24f, 0.26f, "Outdoor condenser coil", "ملف المكثف الخارجي", "Outdoor / rooftop condenser deck", "Rejects heat to ambient outdoor air.", "Blocked coil causes high head pressure (HP / E1).", "Wash coil fins and check condensing subcooling.", null, listOf("Unit-specific coil")),
        FaultDiagramComponent(3, 0.40f, 0.18f, "Condenser fan motor", "محرك مروحة المكثف", "Top condenser discharge", "Maintains airflow across condenser coil.", "Failed fan motor or capacitor triggers E1 / HP cutout.", "Measure capacitor μF and motor amperage.", null, listOf("Confirm shaft, RPM & voltage")),
        FaultDiagramComponent(4, 0.48f, 0.56f, "TXV / expansion device & drier", "صمام التمدد والفلتر المجفف", "Liquid line before evaporator", "Reduces high-pressure liquid to low-pressure cold refrigerant.", "Restricted drier or stuck TXV causes E2 / LP freeze protection.", "Check superheat and liquid-line ΔT across drier.", "032F1206", listOf("Confirm tonnage & refrigerant type")),
        FaultDiagramComponent(5, 0.68f, 0.44f, "Indoor evaporator coil", "ملف المبخر الداخلي", "Indoor air-handling section", "Cools and dehumidifies supply air.", "Dirty filter or iced coil triggers LP / E2 freeze cutout.", "Inspect return filters and evaporator ΔT.", null, listOf("Unit-specific coil")),
        FaultDiagramComponent(6, 0.84f, 0.44f, "Indoor supply blower motor", "محرك مروحة الهواء الداخلي", "Indoor discharge section", "Circulates cool air through zone ductwork.", "Tripped blower motor causes coil icing and E2 low-pressure lockouts.", "Check belt tension, blower wheel, and motor relay.", null, listOf("Confirm HP/kW & mounting frame")),
        FaultDiagramComponent(7, 0.34f, 0.44f, "HP / LP pressure switches", "مفاتيح الضغط العالي والمنخفض", "Refrigerant manifold", "Protects compressor against unsafe high or low refrigerant pressures.", "Trips E1/HP or E2/LP circuits when pressures exceed design limits.", "Check manifold pressures and switch continuity.", "060-124166", listOf("Danfoss KP 15 / OEM cutout switches")),
        FaultDiagramComponent(8, 0.74f, 0.78f, "Main control PCB & thermostat", "لوحة التحكم والثرموستات", "Electrical control compartment", "Sequences compressor contactor, blowers, and fault protection.", "Failed relay, blown 24V fuse, or sensor error prevents cooling.", "Verify 24VAC transformer output and thermostat Y/G call signals.", "00RWD68-BMS", listOf("Confirm unit model & board revision"))
    )
}
