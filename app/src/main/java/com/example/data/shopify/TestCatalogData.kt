package com.example.data.shopify

import com.example.R
import com.example.data.model.EquipmentCategory
import com.example.data.model.FaultCodeEntry
import com.example.data.model.FaultDiagramComponent
import com.example.data.model.PromotionBanner
import com.example.data.model.ShopifyOrderSummary
import com.example.data.model.SparePart

/**
 * Clearly marked TEST DATA used ONLY when live Shopify Storefront credentials are not yet configured
 * in the AI Studio Secrets panel. Covers all 9 Energia Cooling HVAC categories and preserves exact
 * OEM part numbers including leading zeros.
 */
object TestCatalogData {

    val testParts: List<SparePart> = listOf(
        SparePart(
            id = "ec-honeywell-m847a1080",
            partNumber = "M847A1080",
            name = "Honeywell M847A1080 Draft Damper Actuator, 24 Vac, 45° Maximum Rotation",
            nameAr = "مشغل دامبر هانيويل M847A1080 جهد 24 فولت دوران 45 درجة",
            manufacturer = "Honeywell",
            equipmentCategory = EquipmentCategory.AHU_FAHU_FCU,
            productType = "Damper Actuator",
            compatibleEquipment = listOf("AHU / FAHU Zone Dampers", "Commercial Draft Damper Assemblies"),
            technicalDescription = "24 Vac spring-return draft damper actuator with 45° maximum rotation for commercial HVAC zone and AHU damper control.",
            technicalDescriptionAr = "مشغل دامبر 24 فولت بعودة زنبركية وزاوية دوران قصوى 45 درجة لوحدات مناولة الهواء.",
            priceAed = 870.00,
            confirmedStockStatus = "Available to order online (TEST DATA)",
            confirmedDeliveryInfo = "UAE & GCC dispatch — confirmed on quotation (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "honeywell-m847a1080-draft-damper-actuator",
            popular = true,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-daikin-002475j",
            partNumber = "002475J",
            name = "Daikin OEM Suction / Coil Thermistor Sensor (002475J)",
            nameAr = "حساس ثيرمستور دايكن أصلي (002475J)",
            manufacturer = "Daikin",
            equipmentCategory = EquipmentCategory.VRV_VRF,
            productType = "Thermistor / Sensor",
            compatibleEquipment = listOf("Daikin VRV III / VRV IV Outdoor & Indoor Units (confirm nameplate)"),
            technicalDescription = "Genuine Daikin temperature thermistor assembly preserving leading-zero OEM code 002475J for VRV suction/discharge monitoring.",
            technicalDescriptionAr = "حساس حرارة ثيرمستور أصلي من دايكن لأنظمة VRV.",
            priceAed = 185.00,
            confirmedStockStatus = "Confirmed in stock — Dubai (TEST DATA)",
            confirmedDeliveryInfo = "Same-day Dubai dispatch / 24h UAE (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "daikin-thermistor-002475j",
            popular = true,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-copeland-zr21k5e",
            partNumber = "ZR21K5E",
            name = "Copeland Scroll Compressor ZR21K5E-PFV / TFD (R407C / R134a)",
            nameAr = "ضاغط كوبلاند سكرول ZR21K5E",
            manufacturer = "Copeland",
            equipmentCategory = EquipmentCategory.DX_SPLIT,
            productType = "Compressor",
            compatibleEquipment = listOf("Commercial DX Split & Ducted Units (confirm voltage suffix)"),
            technicalDescription = "Emerson Copeland scroll compressor for commercial air conditioning systems. Verify exact voltage suffix (PFV/TFD) from unit nameplate.",
            technicalDescriptionAr = "ضاغط سكرول كوبلاند لأنظمة التكييف التجارية — يرجى تأكيد الجهد الكهربائي من لوحة البيانات.",
            priceAed = null, // Request Quotation
            confirmedStockStatus = null,
            confirmedDeliveryInfo = null,
            localImageRes = R.drawable.img_part_compressor_1797232302616,
            shopifyProductHandle = "copeland-scroll-zr21k5e",
            popular = true,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-danfoss-032f1206",
            partNumber = "032F1206",
            name = "Danfoss EVR 6 Servo-Operated Solenoid Valve (3/8\" ODF)",
            nameAr = "صمام سولينويد دانفوس EVR 6 قياس 3/8 بوصة",
            manufacturer = "Danfoss",
            equipmentCategory = EquipmentCategory.AIR_COOLED_CHILLERS,
            productType = "Solenoid Valve",
            compatibleEquipment = listOf("Carrier 30XA 252–502", "York YLAA 0100–0200", "Trane RTAF Air-Cooled"),
            technicalDescription = "Normally closed (NC) 2-way solenoid valve for liquid, suction, and hot gas lines in R134a / R410A / R407C commercial chillers. Max working pressure 45.2 bar.",
            technicalDescriptionAr = "صمام سولينويد مغلق عادةً لخطوط السائل والغاز الساخن في مبردات التكييف التجارية بضغط تشغيل أقصى 45.2 بار.",
            priceAed = 345.00,
            confirmedStockStatus = "Confirmed in stock — Dubai Warehouse (TEST DATA)",
            confirmedDeliveryInfo = "Same-day Dubai dispatch / 24h UAE (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "danfoss-evr-6-032f1206",
            popular = true,
            recentlyAdded = false,
            testData = true
        ),
        SparePart(
            id = "ec-copeland-zp120kce",
            partNumber = "001-4820-ZP120",
            name = "Copeland Scroll Compressor ZP120KCE-TFD (10 TR, R410A)",
            nameAr = "ضاغط كوبلاند سكرول ZP120KCE-TFD قدرة 10 طن تبريد",
            manufacturer = "Copeland",
            equipmentCategory = EquipmentCategory.PACKAGED_ROOFTOP,
            productType = "Compressor",
            compatibleEquipment = listOf("Carrier 50TC Rooftop 10–20 TR", "Trane Precedent YSC120", "SKM PACR Packaged"),
            technicalDescription = "Three-phase 380-420V / 50Hz commercial scroll compressor engineered for high-ambient GCC rooftop & packaged HVAC systems.",
            technicalDescriptionAr = "ضاغط سكرول ثلاثي الطور 380-420 فولت مصمم للوحدات السطحية في درجات الحرارة المرتفعة بدول الخليج.",
            priceAed = 4680.00,
            confirmedStockStatus = "Confirmed in stock — Al Quoz Hub (TEST DATA)",
            confirmedDeliveryInfo = "Next-day UAE site delivery (TEST DATA)",
            localImageRes = R.drawable.img_part_compressor_1797232302616,
            shopifyProductHandle = "copeland-scroll-zp120kce",
            popular = true,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-carrier-06na-transducer",
            partNumber = "00PPG000012000",
            name = "Carrier High-Side Discharge Pressure Transducer (0–45 bar)",
            nameAr = "حساس ضغط الطرد العالي كاريير (0-45 بار)",
            manufacturer = "Carrier",
            equipmentCategory = EquipmentCategory.AIR_COOLED_CHILLERS,
            productType = "Pressure Sensor",
            compatibleEquipment = listOf("Carrier 30XA Series", "Carrier 30RB Aquasnap", "Carrier 30XW Water-Cooled"),
            technicalDescription = "OEM ratiometric 5VDC high-pressure transducer with Packard 3-pin sealed connector and 1/4\" SAE flare fitting.",
            technicalDescriptionAr = "حساس ضغط عالي أصلي بجهد 5 فولت وموصل محكم ثلاثي الأطراف لمبردات كاريير.",
            priceAed = 590.00,
            confirmedStockStatus = "Confirmed in stock — Dubai (TEST DATA)",
            confirmedDeliveryInfo = "Same-day courier in Dubai (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "carrier-pressure-transducer-00ppg000012000",
            popular = true,
            recentlyAdded = false,
            testData = true
        ),
        SparePart(
            id = "ec-york-025-29139",
            partNumber = "025-29139-001",
            name = "York Chilled Water Flow Switch & Thermal Sensor Assembly",
            nameAr = "مفتاح تدفق الماء المبرد وحساس الحرارة يورك",
            manufacturer = "York",
            equipmentCategory = EquipmentCategory.WATER_COOLED_CHILLERS,
            productType = "Flow & Temperature Sensor",
            compatibleEquipment = listOf("York YK Centrifugal", "York YVWA Screw Chiller"),
            technicalDescription = "NTC 10k thermistor and thermal dispersion flow assembly for evaporator leaving chilled water protection.",
            technicalDescriptionAr = "حساس حرارة وتدفق للمبخر لحماية مبردات يورك المبردة بالماء.",
            priceAed = null, // Request Quotation — never invent prices
            confirmedStockStatus = null, // Unconfirmed stock — hidden until verified
            confirmedDeliveryInfo = null,
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "york-sensor-025-29139-001",
            popular = false,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-daikin-vrv-pcb",
            partNumber = "0402073J",
            name = "Daikin VRV IV Outdoor Inverter Compressor PCB Module",
            nameAr = "لوحة تحكم انفرتر دايكن VRV IV للوحدة الخارجية",
            manufacturer = "Daikin",
            equipmentCategory = EquipmentCategory.VRV_VRF,
            productType = "Control Board / PCB",
            compatibleEquipment = listOf("Daikin RXYQ12T", "Daikin RXYQ16T", "Daikin RXYQ18T"),
            technicalDescription = "Genuine Daikin inverter power module PCB with integrated IPM thermal protection for VRV IV heat-pump outdoor units.",
            technicalDescriptionAr = "لوحة إلكترونية أصلية لضاغط الانفرتر في وحدات دايكن VRV IV الخارجية.",
            priceAed = null, // Request Quotation
            confirmedStockStatus = null,
            confirmedDeliveryInfo = null,
            localImageRes = R.drawable.img_part_compressor_1797232302616,
            shopifyProductHandle = "daikin-vrv-pcb-0402073j",
            popular = true,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-belimo-lm24a",
            partNumber = "00LM24A-SR",
            name = "Belimo LM24A-SR Modulating Damper Actuator (24V AC/DC, 5 Nm)",
            nameAr = "مشغل دامبر بيليمو LM24A-SR بجهد 24 فولت",
            manufacturer = "Belimo",
            equipmentCategory = EquipmentCategory.AHU_FAHU_FCU,
            productType = "Actuator",
            compatibleEquipment = listOf("AHU Fresh Air & Mixing Dampers", "FAHU Volume Control Dampers"),
            technicalDescription = "Proportional 0–10V modulating rotary actuator for commercial AHU and FAHU air dampers with manual override button.",
            technicalDescriptionAr = "مشغل تناسبي 0-10 فولت لخمدات الهواء في وحدات مناولة الهواء AHU و FAHU.",
            priceAed = 410.00,
            confirmedStockStatus = "Confirmed in stock — Dubai (TEST DATA)",
            confirmedDeliveryInfo = "Same-day Dubai / 24h UAE (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "belimo-lm24a-sr",
            popular = true,
            recentlyAdded = false,
            testData = true
        ),
        SparePart(
            id = "ec-danfoss-kp15",
            partNumber = "060-124166",
            name = "Danfoss KP 15 Dual High/Low Pressure Switch (Auto/Manual Reset)",
            nameAr = "مفتاح ضغط مزدوج دانفوس KP 15 عالي ومنخفض",
            manufacturer = "Danfoss",
            equipmentCategory = EquipmentCategory.REFRIGERATION,
            productType = "Pressure Control",
            compatibleEquipment = listOf("Bitzer Condensing Units", "Cold Room Evaporator Racks", "Commercial DX Condensing"),
            technicalDescription = "Dual pressure control protecting refrigeration compressors from excessively low suction pressure or high discharge pressure.",
            technicalDescriptionAr = "مفتاح ضغط مزدوج لحماية ضواغط أنظمة التبريد من انخفاض ضغط السحب أو ارتفاع ضغط الطرد.",
            priceAed = 265.00,
            confirmedStockStatus = "Confirmed in stock (TEST DATA)",
            confirmedDeliveryInfo = "24h UAE delivery (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "danfoss-kp15-060-124166",
            popular = false,
            recentlyAdded = false,
            testData = true
        ),
        SparePart(
            id = "ec-siemens-rwd68",
            partNumber = "00RWD68-BMS",
            name = "Siemens Synco / RWD68 Universal HVAC & Chiller Controller",
            nameAr = "وحدة تحكم سيمنز RWD68 لأنظمة التكييف و BMS",
            manufacturer = "Siemens",
            equipmentCategory = EquipmentCategory.CONTROLS_BMS,
            productType = "BMS Controller",
            compatibleEquipment = listOf("AHU Supply Air Control", "Chilled Water Valve Loops", "Modbus/BACnet BMS Panels"),
            technicalDescription = "Standalone electronic universal controller with 2 universal inputs and 2 modulating 0–10V outputs for temperature/humidity loops.",
            technicalDescriptionAr = "وحدة تحكم إلكترونية شاملة للتحكم بدرجة الحرارة والرطوبة في وحدات AHU وأنظمة BMS.",
            priceAed = 740.00,
            confirmedStockStatus = "Confirmed in stock (TEST DATA)",
            confirmedDeliveryInfo = "1–2 business days UAE (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "siemens-rwd68-controller",
            popular = false,
            recentlyAdded = true,
            testData = true
        ),
        SparePart(
            id = "ec-grundfos-seal",
            partNumber = "0096511844",
            name = "Grundfos Mechanical Shaft Seal Kit (SiC/SiC EPDM, 22mm)",
            nameAr = "طقم مانع تسرب ميكانيكي لمضخات جروندفوس 22 مم",
            manufacturer = "Grundfos",
            equipmentCategory = EquipmentCategory.PUMPS,
            productType = "Pump Seal Kit",
            compatibleEquipment = listOf("Grundfos CR 32 / CR 45", "Chilled Water Secondary Pumps"),
            technicalDescription = "Balanced cartridge mechanical shaft seal rated for chilled water and glycol HVAC pumping loops up to 16 bar.",
            technicalDescriptionAr = "مانع تسرب ميكانيكي متوازن لمضخات المياه المبردة بضغط حتى 16 بار.",
            priceAed = 620.00,
            confirmedStockStatus = "Confirmed in stock (TEST DATA)",
            confirmedDeliveryInfo = "Same-day Dubai pickup / 24h delivery (TEST DATA)",
            localImageRes = R.drawable.img_part_compressor_1797232302616,
            shopifyProductHandle = "grundfos-seal-kit-0096511844",
            popular = false,
            recentlyAdded = false,
            testData = true
        ),
        SparePart(
            id = "ec-honeywell-v4043",
            partNumber = "00V4043H1056",
            name = "Honeywell 2-Port Motorized Chilled Water Valve (3/4\", 230V)",
            nameAr = "صمام مياه مبردة بمحرك هانيويل منفذين 3/4 بوصة",
            manufacturer = "Honeywell",
            equipmentCategory = EquipmentCategory.DX_SPLIT,
            productType = "Motorized Valve",
            compatibleEquipment = listOf("Fan Coil Units (FCU)", "Ducted Split Hydronic Coils"),
            technicalDescription = "Spring-return 2-way motorized zone valve with auxiliary end switch and replaceable actuator head.",
            technicalDescriptionAr = "صمام منطقة بمحرك ثنائي الاتجاه مع مفتاح طرفي مساعد ورأس قابل للاستبدال.",
            priceAed = 295.00,
            confirmedStockStatus = "Confirmed in stock (TEST DATA)",
            confirmedDeliveryInfo = "Same-day Dubai courier (TEST DATA)",
            localImageRes = R.drawable.img_part_valve_controller_1797232304314,
            shopifyProductHandle = "honeywell-v4043h1056",
            popular = false,
            recentlyAdded = true,
            testData = true
        )
    )

    val testPromotions: List<PromotionBanner> = listOf(
        PromotionBanner(
            id = "promo-summer-chiller",
            titleEn = "UAE Peak Summer Readiness",
            titleAr = "جاهزية الصيف في الإمارات",
            subtitleEn = "Use code COOL5 for 5% off in-stock Danfoss & Belimo valves (TEST DATA)",
            subtitleAr = "استخدم الرمز COOL5 لخصم 5% على صمامات دانفوس وبيليمو المتوفرة (بيانات تجريبية)",
            promoCode = "COOL5",
            categoryFilter = EquipmentCategory.AIR_COOLED_CHILLERS,
            testData = true
        ),
        PromotionBanner(
            id = "promo-same-day-dubai",
            titleEn = "Express Dubai & GCC Sourcing",
            titleAr = "توريد سريع في دبي والخليج",
            subtitleEn = "Upload any faded nameplate in AI Parts Finder for priority sourcing",
            subtitleAr = "ارفع صورة لوحة البيانات في الباحث الذكي للتوريد السريع",
            promoCode = null,
            categoryFilter = null,
            testData = true
        )
    )

    val testOrders: List<ShopifyOrderSummary> = listOf(
        ShopifyOrderSummary(
            orderNumber = "#EC-1042 (TEST)",
            dateLabel = "10 Dec 2026",
            totalAed = 1035.00,
            fulfillmentStatus = "Out for delivery — Dubai Al Quoz",
            trackingNumber = "ARAMEX-994128044",
            itemsSummary = "2× Danfoss EVR 6 (032F1206), 1× Belimo LM24A-SR",
            testData = true
        )
    )

    val faultCodeDatabase: List<FaultCodeEntry> = listOf(
        FaultCodeEntry(
            equipmentCategory = EquipmentCategory.AIR_COOLED_CHILLERS,
            manufacturer = "Carrier",
            modelSeries = "30XA / 30RB Series",
            errorCode = "A01 / E42",
            faultTitle = "High Discharge Pressure / Circuit A Protection",
            manufacturerNote = "A fault code never automatically confirms a component has failed. Verify condenser airflow, refrigerant charge, and exact 30XA unit sub-model against Carrier service documentation before ordering.",
            possibleComponents = listOf(
                FaultDiagramComponent(
                    markerNumber = 1,
                    xFraction = 0.48f,
                    yFraction = 0.22f,
                    name = "Condenser Fan Assembly / VFD",
                    nameAr = "مروحة المكثف",
                    locationInsideEquipment = "Top deck above V-bank condenser coils",
                    functionDescription = "Rejects heat from high-pressure refrigerant vapor across the aluminum fin condenser coil.",
                    relationshipToFault = "Failed fan motor, tripped fan breaker, or blocked coil reduces heat rejection and spikes discharge pressure.",
                    technicalDetails = "Inspect fan motor windings, contactor auxiliary contacts, and condenser coil fin cleanliness. Measure subcooling and ambient ΔT per Carrier 30XA manual.",
                    linkedPartNumber = null,
                    compatibleModels = listOf("Carrier 30XA 172–502 (confirm voltage & fan diameter)")
                ),
                FaultDiagramComponent(
                    markerNumber = 2,
                    xFraction = 0.51f,
                    yFraction = 0.50f,
                    name = "Discharge Pressure Transducer / Liquid Solenoid",
                    nameAr = "حساس ضغط الطرد / صمام السولينويد",
                    locationInsideEquipment = "Center refrigerant header & liquid line manifold",
                    functionDescription = "Reports high-side refrigerant pressure to the Pro-Dialog controller and controls liquid line flow.",
                    relationshipToFault = "Sensor signal drift or stuck solenoid valve can report false high-pressure trips or restrict flow.",
                    technicalDetails = "Compare transducer reading on Pro-Dialog screen against calibrated manifold gauge pressure. Verify 5VDC excitation and 0.5–4.5V signal.",
                    linkedPartNumber = "00PPG000012000",
                    compatibleModels = listOf("Carrier 30XA Series", "Carrier 30RB Aquasnap")
                ),
                FaultDiagramComponent(
                    markerNumber = 3,
                    xFraction = 0.41f,
                    yFraction = 0.72f,
                    name = "Screw / Scroll Compressor Assembly",
                    nameAr = "وحدة الضاغط",
                    locationInsideEquipment = "Lower-left insulated compressor bay",
                    functionDescription = "Compresses low-pressure suction vapor to high-pressure discharge gas.",
                    relationshipToFault = "High discharge temperature or mechanical overload can trigger high-pressure safety lockouts.",
                    technicalDetails = "Check oil level sight glass, slide valve solenoid resistance, and compressor discharge thermistor before diagnosing internal compressor wear.",
                    linkedPartNumber = "032F1206",
                    compatibleModels = listOf("Carrier 30XA 252–502")
                ),
                FaultDiagramComponent(
                    markerNumber = 4,
                    xFraction = 0.59f,
                    yFraction = 0.65f,
                    name = "Evaporator Heat Exchanger & Flow Sensor",
                    nameAr = "المبخر وحساس التدفق",
                    locationInsideEquipment = "Lower-right insulated chilled-water section",
                    functionDescription = "Transfers heat from chilled water loop to evaporating refrigerant.",
                    relationshipToFault = "Low chilled water flow or fouled plates disrupts load balance and refrigerant superheat.",
                    technicalDetails = "Check evaporator water pressure drop (ΔP) across strainer and verify chilled water leaving temperature sensor accuracy.",
                    linkedPartNumber = "025-29139-001",
                    compatibleModels = listOf("Verify exact chiller model & sensor thread")
                ),
                FaultDiagramComponent(
                    markerNumber = 5,
                    xFraction = 0.70f,
                    yFraction = 0.42f,
                    name = "Main Control Panel & HP Switch Circuit",
                    nameAr = "لوحة التحكم الكهربائية",
                    locationInsideEquipment = "Right-side IP54 electrical enclosure",
                    functionDescription = "Houses PLC/Pro-Dialog board, contactors, and safety pressure cutout relays.",
                    relationshipToFault = "Loose safety-chain terminal or faulty controller input channel can latch high-pressure alarms.",
                    technicalDetails = "Verify continuity across manual-reset HP switch terminals and check 24VAC control transformer output under load.",
                    linkedPartNumber = "00RWD68-BMS",
                    compatibleModels = listOf("Confirm controller revision & firmware")
                )
            )
        ),
        FaultCodeEntry(
            equipmentCategory = EquipmentCategory.VRV_VRF,
            manufacturer = "Daikin",
            modelSeries = "VRV IV (RXYQ-T)",
            errorCode = "L5 / E3",
            faultTitle = "Inverter Overcurrent / High Pressure Switch Actuation",
            manufacturerNote = "Never replace an inverter PCB solely from an L5/E3 code. Measure compressor winding insulation (Megger), verify stop valves are open, and consult the exact Daikin RXYQ-T service manual.",
            possibleComponents = listOf(
                FaultDiagramComponent(
                    markerNumber = 1,
                    xFraction = 0.70f,
                    yFraction = 0.42f,
                    name = "Outdoor Inverter Compressor PCB",
                    nameAr = "لوحة انفرتر الضاغط",
                    locationInsideEquipment = "Right electrical control compartment",
                    functionDescription = "Drives variable-frequency DC inverter compressor speed and monitors phase current.",
                    relationshipToFault = "Damaged IPM transistor stage or DC bus ripple can trigger L5 instantaneous overcurrent.",
                    technicalDetails = "Perform diode-check across P-U/V/W and N-U/V/W terminals with power isolated and DC bus capacitors discharged (<10VDC).",
                    linkedPartNumber = "0402073J",
                    compatibleModels = listOf("Daikin RXYQ12T", "Daikin RXYQ16T", "Daikin RXYQ18T")
                ),
                FaultDiagramComponent(
                    markerNumber = 2,
                    xFraction = 0.51f,
                    yFraction = 0.50f,
                    name = "High Pressure Sensor / Expansion Valve",
                    nameAr = "حساس الضغط العالي وصمام التمدد",
                    locationInsideEquipment = "Center piping manifold",
                    functionDescription = "Regulates refrigerant mass flow and monitors condensing pressure.",
                    relationshipToFault = "Stuck EEV or overcharge causes high condensing pressure (E3) and elevated compressor amps.",
                    technicalDetails = "Verify EEV coil resistance across stepper windings and inspect liquid receiver subcooling.",
                    linkedPartNumber = "032F1206",
                    compatibleModels = listOf("Confirm VRV model nameplate before ordering")
                ),
                FaultDiagramComponent(
                    markerNumber = 3,
                    xFraction = 0.41f,
                    yFraction = 0.72f,
                    name = "Inverter Scroll Compressor",
                    nameAr = "ضاغط سكرول انفرتر",
                    locationInsideEquipment = "Lower-left sound-blanket compartment",
                    functionDescription = "Variable-speed refrigerant compression for multi-zone indoor units.",
                    relationshipToFault = "Locked rotor, slugging, or ground fault triggers L5 overcurrent protection.",
                    technicalDetails = "Check phase-to-phase resistance balance and winding resistance to earth (>10 MΩ).",
                    linkedPartNumber = "001-4820-ZP120",
                    compatibleModels = listOf("Model confirmation required from nameplate")
                )
            )
        ),
        FaultCodeEntry(
            equipmentCategory = EquipmentCategory.WATER_COOLED_CHILLERS,
            manufacturer = "York",
            modelSeries = "YVWA / YK Series",
            errorCode = "LCWT-04",
            faultTitle = "Low Evaporator Water Flow / Freeze Protection",
            manufacturerNote = "Verify chilled water pump operation, strainer differential pressure, and BMS valve position before replacing sensors.",
            possibleComponents = listOf(
                FaultDiagramComponent(
                    markerNumber = 1,
                    xFraction = 0.59f,
                    yFraction = 0.65f,
                    name = "Chilled Water Flow Switch & NTC Sensor",
                    nameAr = "مفتاح التدفق وحساس حرارة الماء",
                    locationInsideEquipment = "Evaporator leaving chilled water nozzle",
                    functionDescription = "Confirms minimum water velocity and monitors freeze protection threshold.",
                    relationshipToFault = "Drifted thermistor or scaled flow paddle can falsely trip freeze/flow alarms.",
                    technicalDetails = "Compare sensor ohm value against York 10k NTC curve and bleed air from evaporator water box.",
                    linkedPartNumber = "025-29139-001",
                    compatibleModels = listOf("York YK Centrifugal", "York YVWA Screw Chiller")
                ),
                FaultDiagramComponent(
                    markerNumber = 2,
                    xFraction = 0.51f,
                    yFraction = 0.50f,
                    name = "Chilled Water Pump Mechanical Seal",
                    nameAr = "مانع تسرب مضخة المياه المبردة",
                    locationInsideEquipment = "Chilled water loop pump discharge",
                    functionDescription = "Maintains hydraulic pressure and prevents air ingress into chilled water loop.",
                    relationshipToFault = "Leaking seal or air-locked pump drops flow below chiller minimum GPM.",
                    technicalDetails = "Inspect pump suction/discharge pressure gauges and verify no shaft seal seepage.",
                    linkedPartNumber = "0096511844",
                    compatibleModels = listOf("Grundfos CR 32 / CR 45")
                )
            )
        )
    )
}
