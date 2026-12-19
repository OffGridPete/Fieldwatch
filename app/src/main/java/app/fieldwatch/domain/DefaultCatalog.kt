package app.fieldwatch.domain

import java.util.UUID

object DefaultCatalog {
    /**
     * Tesla phone-as-key uses Apple iBeacon layout (0x004C type 0x02 length 0x15)
     * so iOS can find the car in the background. That is the Tesla row, not iBeacon.
     */
    const val TESLA_IBEACON_MFG_PREFIX = "021574278BDAB64445208F0C720EAF059935"

    /**
     * Atrius cart tags advertise Apple iBeacon layout (0x004C type 0x02
     * length 0x15) with this UUID, plus service 0xB1BB. Not Acuity company 0x0346
     * on the hundreds of cart radios (Florida stores, 2026-09-02; a Walmart, 2026-10-04).
     * The advertisement does not name the store.
     */
    const val TARGET_ATRIUS_IBEACON_MFG_PREFIX = "02155993A94C7D974DF79ABFE493BFD5D000"

    /**
     * DJI company 0x08AA manufacturer-data model id (u16 LE). Osmo cameras sit
     * in 0x0006–0x0022. Aircraft (Mavic 3 0x0070, Neo 2 0x007e, …) do not.
     * Power 2000 advertised 0x1194 (4500) once (Power2000-1006HZ, 2026-10-04).
     * That id is a decode label only. The DJI Power row matches the name.
     * Do not put bare mfg(0x08AA) on the Osmo or DJI Power row — that is every DJI radio.
     */
    val OSMO_CAMERA_MFG_PREFIXES = listOf(
        "0600", // Osmo Action 1
        "1000", // Osmo Action 2
        "1200", // Osmo Action 3
        "1400", // Osmo Action 4
        "1500", // Osmo Action 5 Pro / Xtra Edge Pro
        "1700", // Osmo 360
        "1800", // Osmo Action 6
        "1900", // Osmo Nano
        "2000", // Osmo Pocket 3
        "2100", // Osmo Pocket 4
        "2200", // Osmo Pocket 4 Pro
    )

    /**
     * Stock palette slots by device class. Same index as [Palette.fleet].
     * Operators can still change any row in the editor.
     */
    private object Hue {
        const val MESH = 0          // phosphor green — LoRa / community mesh
        const val SURVEILLANCE = 1  // amber — ALPR / Flock-family / municipal cameras
        const val DRONE = 1         // same amber; class (not color) splits poles vs aircraft
        const val HACKING = 2       // red — pentest kit and cheap UART overlays
        const val TRACKER = 3       // cyan — SmartTag / Tile / Pebblebee
        const val FIND_MY = 4       // purple — Apple/Google phones and Find My tags
        const val GLASSES = 5       // orange — smart glasses
        const val AUDIO = 5         // same orange; class splits glasses vs headphones / speakers
        const val CAMERA = 6        // silver — consumer / action cameras (not poles)
        const val HOME_CAM = 6      // silver — PCs / home IoT / retail signage
        const val LAW = 7           // teal — public safety / vehicle (class splits them)
        const val VEHICLE = 7       // same teal; class (not color) splits LE vs civilian vehicle
        const val MILITARY = 7      // same teal; class splits a military set from those two
        const val HEALTH = 8        // clinical blue — scanners, BP, scales, CGM
    }

    /**
     * Bookmark these on first launch / Restore so they beep (and speak, with Voice on).
     * Extra attention rows: body-cam / public-safety APs, camera glasses,
     * recording wearables, pentest kit, and roadside / public camera + ALPR.
     * Plus every built-in Drone-class row. Not Tesla, not headphones, not
     * UniFi Protect, not BlueTOAD Spectra, not BlipTrack, not access-control locks.
     */
    fun defaultWatchlist(): List<WatchTarget> =
        fleets()
            .filter { it.builtIn && (it.attentionNote.isNotBlank() || it.kind == SignatureClass.DRONE) }
            .sortedBy { it.name.lowercase() }
            .map { fleet ->
                WatchTarget(id = "watch-${fleet.id}", fleetId = fleet.id, label = fleet.name)
            }

    fun fleets(): List<Fleet> = listOf(
        flockCameras(),
        liteOnCameraRadio(),
        ravenAcoustic(),
        airTags(),
        smartTags(),
        tileTrackers(),
        ibeacon(),
        targetAtriusBasket(),
        minew(),
        estimote(),
        kontakt(),
        penguin(),
        dultTracker(),
        pigvision(),
        fsExtBattery(),
        appleDevice(),
        homekit(),
        matter(),
        bthome(),
        exposureNotification(),
        appleAudio(),
        microsoftDevice(),
        tesla(),
        teslaTstpms(),
        ford(),
        hondaMotor(),
        hyundaiMotor(),
        toyota(),
        nissanMotor(),
        subaru(),
        bmw(),
        volkswagen(),
        porsche(),
        jaguarLandRover(),
        bydAuto(),
        googleDevice(),
        fastPair(),
        sony(),
        bose(),
        garmin(),
        amazon(),
        sidewalk(),
        fitbit(),
        polar(),
        oura(),
        logitech(),
        jblHarman(),
        sonos(),
        gopro(),
        osmo(),
        insta360(),
        dji(),
        djiPower(),
        xiaomiMiHome(),
        remoteId(),
        skydio(),
        autel(),
        parrot(),
        hoverAir(),
        tello(),
        potensic(),
        holyStone(),
        hubsan(),
        yuneec(),
        swellPro(),
        crazyflie(),
        expressLrs(),
        tbsCrossfire(),
        netgear(),
        tpLink(),
        asus(),
        linksys(),
        eero(),
        googleWifi(),
        huawei(),
        plume(),
        phoneHotspot(),
        dlink(),
        dwnet(),
        belkin(),
        xfinity(),
        spectrum(),
        attWifi(),
        verizon(),
        starlink(),
        meraki(),
        cisco(),
        aruba(),
        ruckus(),
        ruijie(),
        fortinet(),
        mikrotik(),
        engenius(),
        zyxel(),
        peplink(),
        openwrt(),
        arris(),
        mist(),
        tMobile(),
        humax(),
        sagemcom(),
        arcadyan(),
        askey(),
        calix(),
        nokiaNsn(),
        airties(),
        tenda(),
        wavlink(),
        sercomm(),
        luxul(),
        sophos(),
        aumovio(),
        centuryLink(),
        gmHotspot(),
        audiMmi(),
        extremeNetworks(),
        adtran(),
        cambium(),
        trendnet(),
        cudy(),
        snapAv(),
        vantiva(),
        hitron(),
        actiontec(),
        buffalo(),
        grandstream(),
        edgecore(),
        watchGuard(),
        mojo(),
        winegard(),
        inseego(),
        franklin(),
        synology(),
        glInet(),
        chipolo(),
        pebblebee(),
        findHub(),
        verkada(),
        vigilant(),
        eufy(),
        wyze(),
        ring(),
        arlo(),
        nest(),
        nestThermostat(),
        nestWeave(),
        ecobee(),
        sensi(),
        honeywellHome(),
        haiku(),
        tuya(),
        seos(),
        augustLock(),
        schlage(),
        nuki(),
        salto(),
        dormakaba(),
        lockly(),
        kevo(),
        masterLock(),
        igloohome(),
        tedee(),
        paxton(),
        kwikset(),
        myq(),
        chevroletHotspot(),
        uconnect(),
        carPlay(),
        carlink(),
        rivian(),
        goodyearTpms(),
        schraderTpms(),
        pacificTpms(),
        hufTpms(),
        foboTpms(),
        aftermarketTpms(),
        sytpms(),
        tireCheck(),
        tpmsService(),
        ruuvi(),
        blueMaestro(),
        sensorPush(),
        samsara(),
        govee(),
        hpPrinter(),
        epson(),
        lgWebosTv(),
        roku(),
        nespresso(),
        radiacode(),
        shokz(),
        mercedesMbux(),
        motive(),
        peopleNet(),
        cradlepoint(),
        airlink(),
        compex(),
        utilityInc(),
        tapo(),
        reolink(),
        ezviz(),
        hikvision(),
        hikmicroOptics(),
        pulsarOptics(),
        steinerBurrisThermal(),
        steinerLrf(),
        dahua(),
        meshtastic(),
        helium(),
        meshCore(),
        bitchat(),
        goTenna(),
        senseCap(),
        rakWisGate(),
        rnode(),
        icomId52(),
        icomIc705(),
        icomId5200(),
        icomUt137(),
        icomVs3(),
        yaesuSsmBt10(),
        yaesuSsmBt20(),
        kenwoodKhs55Bt(),
        kenwoodKhs56Bt(),
        vgcBhm88(),
        benshiRadio(),
        tidradioTdH9(),
        wirelessCpsRadio(),
        blePttButton(),
        bleKissTnc(),
        codaPttButton(),
        ainaSmartButton(),
        genetec(),
        blueToadSpectra(),
        blipTrack(),
        hanwhaWisenet(),
        uniview(),
        rhombus(),
        rekor(),
        axon(),
        watchGuardVideo(),
        digitalAlly(),
        revealMedia(),
        wolfcom(),
        panasonicIpro(),
        avigilon(),
        axis(),
        haydenAi(),
        miovision(),
        tattile(),
        liveViewLvt(),
        unifi(),
        unifiAp(),
        unifiProtect(),
        hobbyBleSerial(),
        metaGlasses(),
        metaQuest(),
        snapSpectacles(),
        vuzix(),
        brilliantFrame(),
        mentraLive(),
        evenG1(),
        rayNeo(),
        hak5Pineapple(),
        flipperZero(),
        pwnagotchi(),
        marauderDeauther(),
        ghostEsp(),
        bruceFirmware(),
        porkchop(),
        pokemonGoPlus(),
        hatch(),
        bhyve(),
        samsungAppliance(),
        ecoWater(),
        fieldy(),
        plaud(),
        limitlessPendant(),
        beePendant(),
        pocket(),
        omiPendant(),
        friendPendant(),
        retailLedSign(),
        electronicShelfLabel(),
        honeywellXenonHc(),
        omronHealthcare(),
        withings(),
        dexcom(),
        samsungTv(),
        googleCast(),
        levoit(),
        melk(),
        elkLed(),
        midea(),
        zebra(),
        jlab(),
        escort(),
        gardPro(),
        chb(),
        vizio(),
        owlet(),
        tandem(),
        sleepTracker(),
        whoop(),
        soundcore(),
        hume(),
        platco(),
        harpBt(),
        gt201(),
        neewer(),
        mai70(),
        blackvue(),
        galaxyWatch(),
        galaxyBuds(),
        phillipsConnect(),
        acuityLighting(),
        cobra(),
        jlgClearSky(),
        gmPhoneAsKey(),
        lgAppliance(),
        gliOpenSign(),
        iosix(),
        rove(),
        cardo(),
        mazda(),
        gree(),
        tozo(),
        irobot(),
        lednetwf(),
        ezLynk(),
        trackunit(),
        oontz(),
        itag(),
        viofo(),
        ufoDrone(),
        contixoF22(),
        airLift(),
        blueParrott(),
        danlaw(),
        directed(),
        dreo(),
        gnHearing(),
        starkey(),
        hearingAid(),
        phonak(),
        sonnet3(),
        grundfos(),
        hughesNet(),
        ifit(),
        kia(),
        kuna(),
        lighthouse(),
        lippert(),
        optimum(),
        otodata(),
        prepWizard(),
        procon(),
        pura(),
        redtiger(),
        resMed(),
        rinnai(),
        sennheiser(),
        sonicWall(),
        soundstream(),
        toastPos(),
        turtleBeach(),
        ubee(),
        victron(),
        vivint(),
        airWeigh(),
        amazfit(),
        calamp(),
        maxtrackMxt144(),
        coros(),
        dualIplug(),
        ecolab(),
        eufyLock(),
        invue(),
        oxxo(),
        scenxus(),
        simplisafe(),
        skullcandy(),
        smartWave(),
        starMicronics(),
        trimble(),
        typeSLed(),
        vantrue(),
        wqScooter(),
        clickShare(),
        driveri(),
        marquardt(),
        peztio(),
        triones(),
        typeSDvr(),
        concept2(),
        keiser(),
        lifeFitness(),
        rainBird(),
        rockfordFosgate(),
        veepeak(),
        altec(),
        ankerSolix(),
        banks(),
        blink(),
        brother(),
        caterpillar(),
        ceretone(),
        cfmoto(),
        cycliq(),
        dbit(),
        ecoFlow(),
        enphase(),
        equipmentShare(),
        exfo(),
        fiCollar(),
        fixd(),
        furrion(),
        ingenico(),
        ionAudio(),
        isoTunes(),
        kenwoodDashcam(),
        kodakInstant(),
        komatsu(),
        modernForms(),
        nightOwl(),
        omnipod(),
        onset(),
        openpath(),
        philipsHue(),
        pitBoss(),
        quietCool(),
        razer(),
        ryoko(),
        scanSnap(),
        sleepNumber(),
        stripe(),
        teltonika(),
        thermoPro(),
        widex(),
        winix(),
        yamahaAv(),
        yamahaCcu(),
        canon(),
        square(),
        guardian(),
        uberBeacon(),
        miniAtmosphere(),
        amcrest(),
        cloudEdge(),
        fosBaby(),
        kasaCam(),
        ycc365(),
        vigi(),
        polara(),
        johnsonControls(),
        gentex(),
        monster(),
        tribit(),
        martinLogan(),
        segwayNinebot(),
        pacificTrack(),
        marshall(),
        blueDriver(),
        oralB(),
        furbo(),
        mocreo(),
        huami(),
        movesense(),
        windowsPc(),
        switchBot(),
        shellyBlu(),
        hiLinkLd2410(),
        aranet(),
        airthings(),
        teltonikaEye(),
        allianceBt(),
        qingping(),
        mikrotikTag(),
        hormann(),
        sensirion(),
        tilt(),
        bleScale(),
        chefIq(),
        ela(),
        pebble(),
        sesame(),
        hubble(),
        zwiftController(),
        feniex(),
        vgate(),
        canonPrinter(),
        specializedTurbo(),
        bm6(),
        husqvarna(),
        medcomInspector(),
        improvWifi(),
        eq3(),
        pinecil(),
        eufyScale(),
        playerData(),
        blinkCharging(),
        rachio(),
        pwrview(),
        lgSc9s(),
        flightWall(),
        trane(),
        narwal(),
        dashCam(),
        v100Dashcam(),
        lime(),
        miofive(),
        powerDrive(),
        auraS4t(),
        goPower(),
        coolLed(),
        raycon(),
        sp110e(),
        applePencil(),
        nanoleaf(),
        hunterDouglas(),
        nexar(),
        thinkware(),
        sp548e(),
        speedCheck(),
        ecovacs(),
        aquanta(),
        ringChime(),
        ekg(),
        botslab(),
        glocalMe(),
        ancel(),
        bond(),
        smartBox(),
        earFun(),
        jabra(),
        soundpeats(),
        twinkly(),
        fellowAiden(),
        onnEarbuds(),
        havit(),
        cmfBuds(),
        rt270(),
        shellyPlus(),
        ddpai(),
        sumpAlarm(),
        heavys(),
        seaConnect(),
        cync(),
        easyStart(),
        hpTuners(),
        siteSage(),
        taramps(),
        ufi(),
        vm207(),
        shelly1PmMini(),
        wiz(),
        sram(),
        powerStep(),
        carBack(),
    ).sortedBy { it.name.lowercase() }

    private fun flockCameras() = Fleet(
        id = "fleet-flock-cameras",
        name = "Flock Safety Cameras",
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Flock-style roadside ALPR / camera pole. IEEE B4:1E:52 or a name that starts with Flock-. Current poles are often quiet on Wi-Fi and BLE. LiteOn module prefixes are a separate row, not Extra attention.",
        attentionNote = "Flock-style roadside ALPR / camera pole — reads plates and can be used to locate a vehicle. IEEE B4:1E:52 or a Flock-* SSID is the strong hit. Current poles are often quiet on Wi-Fi and BLE. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            oui("B4:1E:52"),
            glob("Flock-*"),
        ),
    )

    /** Component-vendor prefixes seen on camera boards, including some Flock poles. Not Flock's IEEE block. */
    private fun liteOnCameraRadio() = Fleet(
        id = "fleet-liteon-camera-radio",
        name = "LiteOn camera radio",
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Wi-Fi module prefixes commonly seen on camera boards (LiteOn and similar). 08:3A:88 is Universal Global Scientific Industrial, not Lite-On. Not Flock's IEEE block. Doorbells and other OEM radios use these chips. A name that starts with Flock- or B4:1E:52 is Flock Safety Cameras.",
        builtIn = true,
        rules = buildList {
            listOf(
                "70:C9:4E", "3C:91:80", "D8:F3:BC", "80:30:49",
                "14:5A:FC", "14:B5:CD", "74:4C:A1", "08:3A:88", "9C:2F:9D", "C0:35:32",
                "94:08:53", "E0:0A:F6", "E4:AA:EA", "F4:6A:DD", "F8:A2:D6", "24:B2:B9",
                "00:F4:8D", "D0:39:57", "E8:D0:FC", "B8:1E:A4",
                "70:08:94", "58:00:E3", "5C:93:A2", "64:6E:69",
            ).forEach { add(oui(it)) }
            add(vendorIe("00:80:19"))
            add(vendorIe("00:0A:EB"))
        },
    )

    private fun ravenAcoustic() = Fleet(
        id = "fleet-raven",
        name = "Raven / ShotSpotter",
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Flock Raven or ShotSpotter-style acoustic gunshot sensor, usually on a pole with cameras. BLE UUIDs 3100–3500 are the Raven radio. The XUNTONG battery manufacturer ID is Penguin, not this row. Current Flock-family poles are often quiet on Wi-Fi and BLE.",
        builtIn = true,
        rules = listOf(
            name("RAVEN"),
            name("ShotSpotter"),
            name("SoundThinking"),
            name("Shot Spotter"),
            uuid("3100"),
            uuid("3200"),
            uuid("3300"),
            uuid("3400"),
            uuid("3500"),
            oui("D4:11:D6"),
        ),
    )

    private fun airTags() = Fleet(
        id = "fleet-airtag",
        name = "AirTag / Find My",
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Apple AirTag or Find My accessory. iPhones also send Find My so they can be located — that stays on Apple Device unless the name is AirTag. Addresses rotate.",
        builtIn = true,
        rules = listOf(
            name("AirTag"),
            name("Find My"),
            mfgData(0x004C, "12"),
            uuid("FD44"),
        ),
    )

    private fun smartTags() = Fleet(
        id = "fleet-smarttag",
        name = "Samsung SmartTags",
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Samsung SmartTag / SmartTag+ item finder. Matches the name or service FD5A. Addresses often rotate.",
        builtIn = true,
        rules = listOf(
            name("SmartTag"),
            name("Smart Tag"),
            name("Galaxy SmartTag"),
            uuid("FD5A"),
        ),
    )

    private fun ibeacon() = Fleet(
        id = "fleet-ibeacon",
        name = "iBeacon",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Generic proximity beacon. Stores, baskets, TVs, and cars can all send this Apple layout. Some beacons send the company id with the bytes reversed. Mute in a dense mall.",
        builtIn = true,
        rules = listOf(
            mfgData(0x004C, "0215"),
            mfgData(0x4C00, "0215"),
            bleName("iBeacon"),
            bleGlob("*iBeacon*"),
        ),
    )

    private fun targetAtriusBasket() = Fleet(
        id = "fleet-target-atrius",
        name = "Atrius cart tag",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Atrius cart tag. The advertisement does not name the store. Dual-labels with generic iBeacon.",
        builtIn = true,
        rules = listOf(
            mfgData(0x004C, TARGET_ATRIUS_IBEACON_MFG_PREFIX),
            uuid("B1BB"),
        ),
    )

    private fun minew() = Fleet(
        id = "fleet-minew",
        name = "Minew",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Minew location or asset beacon. Often also sends iBeacon or Eddystone on the same radio.",
        builtIn = true,
        rules = listOf(
            oui("AC:23:3F"),
            bleName("Minew"),
            bleGlob("Minew*"),
        ),
    )

    private fun estimote() = Fleet(
        id = "fleet-estimote",
        name = "Estimote",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Store or venue location beacon / sticker. Decoded fields can show Nearable vs telemetry. A beacon that advertises service FE9A matches too.",
        builtIn = true,
        decode = CatalogDecodes.estimote,
        rules = listOf(
            mfg(0x015D),
            uuid("FE9A"),
            bleName("Estimote"),
            bleGlob("Estimote*"),
        ),
    )

    private fun kontakt() = Fleet(
        id = "fleet-kontakt",
        name = "Kontakt.io",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Store or venue location beacon. A tag that sends Kontakt's service still matches. Decoded fields can show battery, TX, and whether it is moving.",
        builtIn = true,
        decode = CatalogDecodes.kontakt,
        rules = listOf(
            mfg(0x01FD),
            bleUuid("FE6A"),
            bleName("Kontakt"),
            bleGlob("Kontakt*"),
        ),
    )

    private fun tileTrackers() = Fleet(
        id = "fleet-tile",
        name = "Tile Trackers",
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Tile item finder. Decoded fields can show a rotating private id — not a serial.",
        builtIn = true,
        decode = CatalogDecodes.tile,
        rules = listOf(
            name("Tile"),
            uuid("FEED"),
            uuid("FEEC"),
        ),
    )

    private fun penguin() = Fleet(
        id = "fleet-penguin",
        name = "Penguin",
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Penguin Flock-family external battery. The XUNTONG BLE manufacturer ID is the usual fingerprint. A name that starts with Penguin- is older firmware. Newer packs often advertise a 10-digit name. Decode fields show the TN serial from manufacturer data when present.",
        attentionNote = "Penguin is a Flock-family external battery (XUNTONG manufacturer ID). A name that starts with Penguin- is older firmware and low uniqueness. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        decode = CatalogDecodes.penguin,
        rules = listOf(
            glob("Penguin-*"),
            mfg(0x09C8),
        ),
    )

    private fun pigvision() = Fleet(
        id = "fleet-pigvision",
        name = "Pigvision",
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Pigvision Flock-family / roadside camera name.",
        attentionNote = "Pigvision is a Flock-family / roadside camera name. Name-only. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Pigvision"),
            name("PigVision"),
            name("PIGVISION"),
            glob("Pigvision*"),
        ),
    )

    private fun fsExtBattery() = Fleet(
        id = "fleet-fs-ext-battery",
        name = "FS Ext Battery",
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "External battery pack usually associated with a Flock-style camera pole. The name FS Ext Battery, or a name that starts with FS Ext, is the hit. Current poles are often quiet on Wi-Fi and BLE.",
        attentionNote = "Usually associated with a Flock-style camera — an external battery pack on the pole. The name is the hit. Current poles are often quiet on Wi-Fi and BLE. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("FS Ext Battery"),
            glob("FS Ext*"),
        ),
    )

    private fun appleDevice() = Fleet(
        id = "fleet-apple-device",
        name = "Apple Device",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "iPhone, iPad, or Mac advertising Continuity (Nearby, Handoff, AirDrop, Instant Hotspot). Find My on this radio is the phone locating itself, not a second AirTag. Not AirPods.",
        builtIn = true,
        rules = listOf(
            mfgData(0x004C, "10"),
            mfgData(0x004C, "0F"),
            mfgData(0x004C, "0B"),
            mfgData(0x004C, "05"),
            mfgData(0x004C, "0C"),
            mfgData(0x004C, "0D"),
            mfgData(0x004C, "0E"),
            mfgData(0x004C, "08"),
            mfgData(0x004C, "0A"),
            name("iPhone"),
            name("iPad"),
            name("MacBook"),
        ),
    )

    private fun homekit() = Fleet(
        id = "fleet-homekit",
        name = "HomeKit",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "HomeKit accessory advertising over Bluetooth. The category and the paired line are what the accessory broadcasts. Not an iPhone and not an AirTag.",
        builtIn = true,
        rules = listOf(
            MatchRule(
                RuleKind.MANUFACTURER_DATA,
                companyId = 0x004C,
                dataPrefixHex = "06",
                radio = RadioKind.BLE,
            ),
        ),
    )

    private fun matter() = Fleet(
        id = "fleet-matter",
        name = "Matter",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Matter device advertising over Bluetooth, usually while it is in setup. Vendor and product IDs are what the device sends. They are not a proof of the retail name.",
        builtIn = true,
        rules = listOf(
            MatchRule(
                RuleKind.SERVICE_UUID,
                text = "FFF6",
                radio = RadioKind.BLE,
            ),
        ),
    )

    private fun bthome() = Fleet(
        id = "fleet-bthome",
        name = "BTHome",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "BTHome v2 sensor or binary sensor (Shelly and many ESPHome devices). Measurements are whatever the device puts in the advertisement. Encrypted packets only show that they are encrypted.",
        builtIn = true,
        rules = listOf(
            MatchRule(
                RuleKind.SERVICE_UUID,
                text = "FCD2",
                radio = RadioKind.BLE,
            ),
        ),
    )

    private fun exposureNotification() = Fleet(
        id = "fleet-exposure-notification",
        name = "Exposure Notification",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "Apple/Google Exposure Notification (COVID-era contact tracing). The identifier rotates and the metadata is encrypted. This is not a finder tag and not a name for the phone.",
        builtIn = true,
        rules = listOf(
            MatchRule(
                RuleKind.SERVICE_UUID,
                text = "FD6F",
                radio = RadioKind.BLE,
            ),
        ),
    )

    private fun appleAudio() = Fleet(
        id = "fleet-apple-audio",
        name = "Apple audio",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "AirPods, Beats, or an Apple TV/speaker advertising AirPlay. Not an AirTag and not the iPhone itself.",
        builtIn = true,
        rules = listOf(
            mfgData(0x004C, "07"),
            mfgData(0x004C, "09"),
            bleName("AirPods"),
            bleName("Beats"),
        ),
    )

    private fun microsoftDevice() = Fleet(
        id = "fleet-microsoft",
        name = "Microsoft Device",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "Windows PC, Surface, or Xbox advertising Swift Pair / Nearby Sharing.",
        builtIn = true,
        rules = listOf(
            mfg(0x0006),
            bleName("Surface"),
            bleName("Xbox"),
        ),
    )

    private fun tesla() = Fleet(
        id = "fleet-tesla",
        name = "Tesla",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Tesla phone-as-key, vehicle, Wall Connector, or TeslaGW Wi-Fi. iOS also sees an iBeacon layout from the car — that is still Tesla, not a mall beacon. Tire sensors are the tsTPMS row.",
        builtIn = true,
        rules = listOf(
            mfg(0x022B),
            uuid("FE96"),
            uuid("FE97"),
            mfgData(0x004C, TESLA_IBEACON_MFG_PREFIX),
            bleName("Tesla"),
            bleName("Cybertruck"),
            bleGlob("S????????????????C"),
            bleGlob("S????????????????D"),
            bleGlob("S????????????????P"),
            bleGlob("S????????????????R"),
            wifiGlob("TeslaGW*"),
            wifiGlob("tesla-vehicle"),
            wifiGlob("TeslaWallConnector*"),
            wifiGlob("Cybertruck*"),
        ),
    )

    private fun ford() = oemVehicle(
        id = "fleet-ford",
        name = "Ford",
        notes = "Ford or Lincoln phone-as-key / infotainment, or a SYNC_ in-car hotspot. Not a dealer Wi-Fi name.",
        rules = listOf(
            mfg(0x0723),
            bleName("Ford"),
            bleName("Lincoln"),
            wifiGlob("SYNC_????????"),
        ),
    )

    private fun hondaMotor() = oemVehicle(
        id = "fleet-honda",
        name = "Honda",
        notes = "Honda or Acura phone-as-key / infotainment.",
        rules = listOf(
            mfg(0x0915),
            bleName("Honda"),
            bleName("Acura"),
        ),
    )

    private fun hyundaiMotor() = oemVehicle(
        id = "fleet-hyundai",
        name = "Hyundai",
        notes = "Hyundai or Genesis phone-as-key / infotainment. Not a dealer Wi-Fi name.",
        rules = listOf(
            mfg(0x0826),
            bleName("Hyundai"),
            bleName("Genesis"),
        ),
    )

    private fun toyota() = oemVehicle(
        id = "fleet-toyota",
        name = "Toyota",
        notes = "Toyota or Lexus phone-as-key, or a factory TOYOTA / LEXUS hotspot.",
        rules = listOf(
            mfg(0x0977),
            bleName("Toyota"),
            bleName("Lexus"),
            wifiGlob("TOYOTA*"),
            wifiGlob("LEXUS*"),
        ),
    )

    private fun nissanMotor() = oemVehicle(
        id = "fleet-nissan",
        name = "Nissan",
        notes = "Nissan or Infiniti phone-as-key / infotainment, a MY ROGUE hotspot, a Wi-Fi name that starts with NISSAN_HotSpot_, or the Wi-Fi name Nissan RSE.",
        rules = listOf(
            mfg(0x0BA6),
            bleName("Nissan"),
            bleName("Infiniti"),
            wifiGlob("MY ROGUE*"),
            wifiGlob("NISSAN_HotSpot_*"),
            wifiGlob("Nissan RSE"),
        ),
    )

    private fun subaru() = oemVehicle(
        id = "fleet-subaru",
        name = "Subaru",
        notes = "Subaru phone-as-key / infotainment. Not Starlink satellite internet.",
        rules = listOf(
            mfg(0x0A10),
            bleName("Subaru"),
        ),
    )

    private fun bmw() = oemVehicle(
        id = "fleet-bmw",
        name = "BMW",
        notes = "BMW phone-as-key or in-car hotspot. Factory BMW_ or DIRECT-BMW Wi-Fi is the car, not a dealer showroom.",
        rules = listOf(
            mfg(0x05EB),
            bleName("BMW"),
            wifiGlob("BMW_*"),
            wifiGlob("DIRECT-BMW*"),
        ),
    )

    private fun volkswagen() = oemVehicle(
        id = "fleet-volkswagen",
        name = "Volkswagen",
        notes = "Volkswagen phone-as-key or My VW hotspot. Skoda, SEAT, and Porsche have their own rows.",
        rules = listOf(
            mfg(0x011F),
            uuid("FE30"),
            uuid("FE31"),
            bleName("Volkswagen"),
            bleName("VW"),
            wifiGlob("My VW*"),
        ),
    )

    private fun porsche() = oemVehicle(
        id = "fleet-porsche",
        name = "Porsche",
        notes = "Porsche phone-as-key or factory Porsche_WLAN hotspot. Separate from Volkswagen.",
        rules = listOf(
            mfg(0x0120),
            bleName("Porsche"),
            wifiGlob("Porsche_WLAN*"),
        ),
    )

    private fun jaguarLandRover() = oemVehicle(
        id = "fleet-jlr",
        name = "Jaguar Land Rover",
        notes = "Jaguar, Land Rover, or Range Rover phone-as-key / infotainment.",
        rules = listOf(
            mfg(0x020B),
            bleName("Jaguar"),
            bleName("Land Rover"),
            bleName("Range Rover"),
        ),
    )

    private fun bydAuto() = oemVehicle(
        id = "fleet-byd",
        name = "BYD",
        notes = "BYD phone-as-key or vehicle BLE. Pattern match, not a specific model.",
        rules = listOf(
            mfg(0x0C34),
            bleName("BYD"),
        ),
    )

    private fun oemVehicle(
        id: String,
        name: String,
        notes: String,
        rules: List<MatchRule>,
    ) = Fleet(
        id = id,
        name = name,
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = notes,
        builtIn = true,
        rules = rules,
    )

    private fun googleDevice() = Fleet(
        id = "fleet-google",
        name = "Google",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "Pixel phone or Chromecast. Fast Pair accessories are the Fast Pair row. A Wi-Fi name that is Chromecast plus four characters is a Chromecast in setup. A longer name does not match. A name with a space does not match.",
        builtIn = true,
        rules = listOf(
            mfg(0x00E0),
            bleName("Pixel"),
            bleName("Chromecast"),
            bleName("Google Pixel"),
            wifiGlob("Chromecast????"),
        ),
    )

    private fun fastPair() = Fleet(
        id = "fleet-fast-pair",
        name = "Fast Pair",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "Android accessory (buds, watch, phone) advertising Fast Pair. Pairing-mode is tap-to-pair; longer ads are already-paired plaza noise. Not a person. Filters can hide the plaza chips.",
        builtIn = true,
        rules = listOf(
            uuid("FE2C"),
        ),
    )

    private fun sony() = Fleet(
        id = "fleet-sony",
        name = "Sony",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Sony headphones, TV, or camera. Bravia TVs also send a generic iBeacon for Cast — Fieldwatch keeps Sony. The Bluetooth name LE_SRS-XB23 is an XB speaker.",
        builtIn = true,
        rules = listOf(
            mfg(0x012D),
            bleName("Sony"),
            bleName("WH-1000"),
            bleName("WF-1000"),
            bleName("WH-CH"),
            bleGlob("WF-C*"),
            bleGlob("LE_WF-C*"),
            bleName("WH-XB"),
            bleName("ULT WEAR"),
            bleGlob("LE_SRS-XB23"),
        ),
    )

    private fun bose() = Fleet(
        id = "fleet-bose",
        name = "Bose",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Bose headphones or speaker. Quiet Charge / QC buds advertise even when in the case.",
        builtIn = true,
        rules = listOf(
            mfg(0x009E),
            uuid("FE21"),
            uuid("FEBE"),
            bleName("Bose"),
        ),
    )

    private fun garmin() = Fleet(
        id = "fleet-garmin",
        name = "Garmin",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Garmin watch, bike computer, inReach messenger, or dezl truck GPS.",
        builtIn = true,
        rules = listOf(
            mfg(0x0087),
            uuid("FE1F"),
            bleName("Garmin"),
            bleGlob("BLE_dēzl*"),
            bleGlob("BLE_dezl*"),
        ),
    )

    private fun amazon() = Fleet(
        id = "fleet-amazon",
        name = "Amazon",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Amazon Echo, Fire, or Kindle when it advertises. Not every AmazonBasics gadget. Amazon Sidewalk (UUID FE03 plus this company ID) is the Sidewalk row, not this one.",
        builtIn = true,
        rules = listOf(
            mfg(0x0171),
            bleName("Echo"),
            bleName("Amazon"),
            bleName("Fire TV"),
        ),
    )

    private fun sidewalk() = Fleet(
        id = "fleet-sidewalk",
        name = "Amazon Sidewalk",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = false,
        notes = "Amazon Sidewalk endpoint or accessory using the AMA UUID and Amazon's company ID. It can take part in Amazon's crowdsourced network. Not a proof of which Amazon product, and not by itself an Echo.",
        builtIn = true,
        rules = listOf(
            MatchRule(RuleKind.SERVICE_UUID, text = "FE03", radio = RadioKind.BLE),
            MatchRule(RuleKind.MANUFACTURER_ID, companyId = 0x0171, radio = RadioKind.BLE),
        ),
    )

    private fun fitbit() = Fleet(
        id = "fleet-fitbit",
        name = "Fitbit",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Fitbit watch or tracker. Advertisements are identity-only; step counts are not in the broadcast. The Bluetooth name Versa 2 is a Versa.",
        builtIn = true,
        rules = listOf(
            mfg(0x018E),
            uuid("FD62"),
            uuid("FD63"),
            bleName("Fitbit"),
            bleGlob("Versa 2"),
        ),
    )

    private fun polar() = Fleet(
        id = "fleet-polar",
        name = "Polar",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Polar heart-rate strap or watch. A strap that also advertises a GoPro heart-rate service stays on this row.",
        builtIn = true,
        rules = listOf(
            mfg(0x006B),
            uuid("FEEE"),
            bleGlob("Polar*"),
        ),
    )

    private fun oura() = Fleet(
        id = "fleet-oura",
        name = "Oura",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Oura wellness ring. Always-on BLE while worn. Pattern match, not that person.",
        builtIn = true,
        rules = listOf(
            mfg(0x02B2),
            bleName("Oura"),
        ),
    )

    private fun logitech() = Fleet(
        id = "fleet-logitech",
        name = "Logitech",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Logitech mouse, keyboard, or webcam. The Bluetooth name M720 Triathlon is that mouse. Office noise.",
        builtIn = true,
        rules = listOf(
            mfg(0x01DA),
            uuid("FE61"),
            bleName("Logitech"),
            bleName("Logi"),
            bleGlob("M720 Triathlon"),
        ),
    )

    private fun jblHarman() = Fleet(
        id = "fleet-jbl",
        name = "JBL / Harman",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "JBL, Harman Kardon, or some car-audio BLE. Headphones, speakers, or a head unit. The Bluetooth names HK Onyx Studio 4 and Onyx Studio 9 are those speakers. A longer name does not match.",
        builtIn = true,
        rules = listOf(
            mfg(0x0057),
            bleName("JBL"),
            bleName("Harman"),
            bleGlob("HK Onyx Studio 4"),
            bleGlob("Onyx Studio 9"),
        ),
    )

    private fun sonos() = Fleet(
        id = "fleet-sonos",
        name = "Sonos",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Sonos home/office speaker. Setup or idle ads. Not a tracker.",
        builtIn = true,
        rules = listOf(
            mfg(0x05A7),
            uuid("FE07"),
            bleName("Sonos"),
        ),
    )

    private fun gopro() = Fleet(
        id = "fleet-gopro",
        name = "GoPro",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "GoPro action camera. The company id is GoPro's. Decoded fields can show whether it is awake, in Wi-Fi AP mode, or pairing. A Polar strap that also advertises a GoPro heart-rate service stays on Polar.",
        builtIn = true,
        decode = CatalogDecodes.gopro,
        rules = listOf(
            uuid("FEA5"),
            uuid("FEA6"),
            bleMfg(0x02F2),
            bleName("GoPro"),
            bleGlob("GoPro*"),
        ),
    )

    private fun osmo() = Fleet(
        id = "fleet-osmo",
        name = "Osmo",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "DJI Osmo handheld / action camera (Action, Pocket, 360, Nano). A Wi-Fi name that starts with osmo_ is this row. Not a flying DJI aircraft.",
        builtIn = true,
        decode = CatalogDecodes.djiModel,
        rules = OSMO_CAMERA_MFG_PREFIXES.map { mfgData(0x08AA, it) } + listOf(
            glob("OsmoAction*"),
            glob("Osmo Action*"),
            glob("OsmoPocket*"),
            glob("Osmo Pocket*"),
            glob("Osmo360*"),
            glob("Osmo 360*"),
            glob("OsmoNano*"),
            glob("Osmo Nano*"),
            glob("XtraEdgePro*"),
            glob("Xtra Edge Pro*"),
            glob("osmo_*"),
        ),
    )

    private fun insta360() = Fleet(
        id = "fleet-insta360",
        name = "Insta360",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Insta360 action / 360 camera. The advertised name is often the model plus serial. Consumer camera, not a pole.",
        builtIn = true,
        rules = listOf(
            mfg(0x10D7),
            name("Insta360"),
            glob("Insta360*"),
            glob("X3 *"),
            glob("X4 *"),
            glob("X5 *"),
            glob("Ace Pro*"),
            glob("GO 3*"),
            glob("GO3*"),
            glob("GO Ultra*"),
            glob("ONE X*"),
            glob("ONE RS*"),
            glob("ONE R *"),
        ),
    )

    private fun dji() = Fleet(
        id = "fleet-dji",
        name = "DJI",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "DJI aircraft, controller, or setup Wi-Fi. Handheld Osmo cameras are the Osmo row. Power stations named Power2000 are the DJI Power row. The older DroneID beacon, vendor IE 26:37:12, labels this row and does not fill a position. In-flight ASTM Remote ID is the Remote ID row.",
        builtIn = true,
        decode = CatalogDecodes.djiModel,
        rules = listOf(
            mfg(0x08AA),
            bleName("DJI"),
            bleGlob("DJI*"),
            wifiName("DJI"),
            wifiGlob("DJI*"),
            vendorIe("26:37:12"),
        ),
    )

    private fun djiPower() = Fleet(
        id = "fleet-dji-power",
        name = "DJI Power",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "DJI Power 2000 portable power station. The Bluetooth name starts with Power2000. Not an aircraft. A DJI radio without that name stays on the DJI row.",
        builtIn = true,
        decode = CatalogDecodes.djiModel,
        rules = listOf(
            bleGlob("Power2000*"),
        ),
    )

    private fun xiaomiMiHome() = Fleet(
        id = "fleet-xiaomi-mihome",
        name = "Xiaomi Mi Home",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Service FE95 is used by sensors, locks, lights, scooters, and bands in that family, including some Qingping sensors. The advertisement names the model when that id is known. An encrypted advertisement still hides the reading. It does not name every device in the family, and it is not a phone.",
        builtIn = true,
        rules = listOf(uuid("FE95")),
    )

    private fun netgear() = Fleet(
        id = "fleet-netgear",
        name = "NETGEAR",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "NETGEAR or Orbi home router / mesh. Renamed SSIDs still hit on the board vendor.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("NETGEAR*"),
                wifiGlob("Netgear*"),
                wifiGlob("Orbi*"),
                wifiName("NETGEAR"),
            ),
            ApVendorOuis.NETGEAR,
        ),
    )

    private fun tpLink() = Fleet(
        id = "fleet-tplink",
        name = "TP-Link",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "TP-Link or Deco home router / mesh. A Tapo camera on a TP-Link board can also hit this row.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("TP-Link*"),
                wifiGlob("TP-LINK*"),
                wifiGlob("TPLink*"),
                wifiGlob("Deco*"),
                wifiName("TP-Link"),
            ),
            ApVendorOuis.TPLINK,
        ),
    )

    private fun asus() = Fleet(
        id = "fleet-asus",
        name = "ASUS",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "ASUS home router or mesh. An ASUS laptop hotspot can also hit.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("ASUS*"),
                wifiGlob("ASUS_*"),
                wifiName("ASUS"),
            ),
            ApVendorOuis.ASUS,
        ),
    )

    private fun linksys() = Fleet(
        id = "fleet-linksys",
        name = "Linksys",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Linksys or Velop home mesh. Some Velop units use Belkin boards. A Bluetooth name Linksys is the setup beacon.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Linksys*"),
                wifiGlob("linksys*"),
                wifiGlob("Velop*"),
                wifiName("Linksys"),
                bleGlob("Linksys*"),
                bleGlob("linksys*"),
                bleName("Linksys"),
            ),
            ApVendorOuis.LINKSYS,
        ),
    )

    private fun eero() = Fleet(
        id = "fleet-eero",
        name = "Eero",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Amazon Eero mesh. Not an Echo speaker.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiName("eero"),
                wifiGlob("eero*"),
                wifiGlob("Eero*"),
            ),
            ApVendorOuis.EERO,
        ),
    )

    private fun googleWifi() = Fleet(
        id = "fleet-google-wifi",
        name = "Google Wifi",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Google Wifi / Nest Wifi mesh. Not a Pixel phone and not a Nest camera.",
        builtIn = true,
        rules = listOf(
            wifiName("Google Wifi"),
            wifiName("GoogleWifi"),
            wifiGlob("Google Wifi*"),
            wifiName("Nest Wifi"),
            wifiGlob("Nest Wifi*"),
        ),
    )

    private fun huawei() = Fleet(
        id = "fleet-huawei",
        name = "Huawei",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Huawei home router, or a phone hotspot on a public Huawei address. Randomized hotspots need the factory SSID. Not Honor.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("HUAWEI*"),
                wifiGlob("Huawei*"),
                wifiName("HUAWEI"),
                wifiName("Huawei"),
            ),
            ApVendorOuis.HUAWEI,
        ),
    )

    private fun plume() = Fleet(
        id = "fleet-plume",
        name = "Plume",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Plume SuperPod / HomePass mesh. ISP-branded pods (xFi and similar) often use the carrier OEM board instead.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Plume*"),
                wifiName("Plume"),
                wifiGlob("SuperPod*"),
                wifiGlob("Superpod*"),
            ),
            ApVendorOuis.PLUME,
        ),
    )

    private fun phoneHotspot() = Fleet(
        id = "fleet-phone-hotspot",
        name = "Phone hotspot",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "Phone personal hotspot on a factory name (AndroidAP, Galaxy, Pixel). Custom hotspot names miss. iPhone hotspots stay on Apple Device.",
        builtIn = true,
        rules = listOf(
            wifiGlob("AndroidAP*"),
            wifiGlob("Galaxy-*"),
            wifiGlob("Galaxy *"),
            wifiGlob("Galaxy_*"),
            wifiGlob("Pixel-*"),
            wifiGlob("Pixel *"),
            wifiGlob("Pixel_*"),
        ),
    )

    private fun dlink() = Fleet(
        id = "fleet-dlink",
        name = "D-Link",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "D-Link home router. Renamed SSIDs still hit on the board vendor.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("D-Link*"),
                wifiGlob("DLink*"),
                wifiGlob("dlink*"),
                wifiGlob("DIR-*"),
            ),
            ApVendorOuis.DLINK,
        ),
    )

    private fun dwnet() = Fleet(
        id = "fleet-dwnet",
        name = "DWnet",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "DWnet consumer / SMB access point. Cloud SSIDs are house names, so the board vendor is the hit.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.DWNET),
    )

    private fun belkin() = Fleet(
        id = "fleet-belkin",
        name = "Belkin",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Belkin home router. Some Linksys Velop units land here too.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Belkin*"),
                wifiGlob("belkin*"),
                wifiName("Belkin"),
            ),
            ApVendorOuis.BELKIN,
        ),
    )

    private fun xfinity() = Fleet(
        id = "fleet-xfinity",
        name = "Xfinity",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Comcast xfinitywifi hotspot or Xfinity / XFSETUP gateway name. Most boxes are Arris / Hitron / Technicolor OEM — those hit the OEM row.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiName("xfinitywifi"),
                wifiGlob("xfinitywifi*"),
                wifiGlob("XFSETUP*"),
                wifiGlob("Xfinity*"),
                wifiGlob("XFINITY*"),
            ),
            ApVendorOuis.COMCAST,
        ),
    )

    private fun spectrum() = Fleet(
        id = "fleet-spectrum",
        name = "Spectrum",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Charter Spectrum setup or hotspot Wi-Fi. Boxes are usually Arris / Hitron / Technicolor OEM.",
        builtIn = true,
        rules = listOf(
            wifiGlob("SpectrumSetup*"),
            wifiGlob("MySpectrumWiFi*"),
            wifiName("SpectrumWiFi"),
            wifiGlob("SpectrumWiFi*"),
            wifiName("Spectrum Mobile"),
            wifiGlob("Spectrum Mobile*"),
            wifiName("Spectrum Free Trial"),
            wifiGlob("Spectrum Free Trial*"),
        ),
    )

    private fun attWifi() = Fleet(
        id = "fleet-att",
        name = "AT&T",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "AT&T hotspot or gateway (attwifi, ATT-GUEST, Pace-style factory names). Many boxes are Pace / Arris OEM.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiName("attwifi"),
                wifiGlob("ATTWIFI*"),
                wifiGlob("ATTWifi*"),
                wifiGlob("ATT-WIFI*"),
                wifiGlob("ATT-Wifi*"),
                wifiGlob("ATT???????"),
                wifiGlob("ATT???????-*"),
                wifiGlob("ATT???????_*"),
                wifiGlob("ATT??????? *"),
                wifiGlob("ATT-GUEST*"),
                wifiGlob("ATT-Guest*"),
                wifiGlob("2WIRE*"),
                wifiGlob("2Wire*"),
            ),
            ApVendorOuis.ATT + ApVendorOuis.TWOWIRE,
        ),
    )

    private fun verizon() = Fleet(
        id = "fleet-verizon",
        name = "Verizon",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Verizon or Fios hotspot / gateway name. A factory name is FWA_ plus six characters. Many FiOS boxes are Actiontec OEM.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Verizon-*"),
                wifiGlob("VerizonFiOS*"),
                wifiGlob("Fios-*"),
                wifiGlob("MyVerizon*"),
                wifiName("Verizon"),
                wifiGlob("FWA_??????"),
            ),
            ApVendorOuis.VERIZON,
        ),
    )

    private fun starlink() = Fleet(
        id = "fleet-starlink",
        name = "Starlink",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Starlink router. The BSSID is often randomized now — the STARLINK name is the usual hit.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("STARLINK*"),
                wifiGlob("Starlink*"),
                wifiName("STARLINK"),
                wifiName("Starlink"),
            ),
            ApVendorOuis.SPACEX,
        ),
    )

    private fun meraki() = Fleet(
        id = "fleet-meraki",
        name = "Meraki",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Cisco Meraki campus / cloud access point. Renamed site SSIDs still hit on the board vendor. Not a camera pole.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Meraki*"),
                wifiName("Meraki"),
            ),
            ApVendorOuis.MERAKI,
        ),
    )

    private fun glInet() = Fleet(
        id = "fleet-glinet",
        name = "GL.iNet",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "GL.iNet travel router. The Wi-Fi name GL-XE3000- plus three characters is a Puli AX. A name that continues with -5G does not match. Chip-module boards without a GL name miss.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("GL-iNet*"),
                wifiGlob("GL-Inet*"),
                wifiGlob("GL-MT*"),
                wifiGlob("GL-AR*"),
                wifiGlob("GL-AXT*"),
                wifiGlob("GL-XE3000-???"),
                wifiName("GL.iNet"),
            ),
            ApVendorOuis.GLINET,
        ),
    )

    private fun chipolo() = Fleet(
        id = "fleet-chipolo",
        name = "Chipolo",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Chipolo item finder. A tag you clip to keys or a bag. A renamed tag still matches the Chipolo Bluetooth service. Find Hub tags stay on the Find Hub row.",
        builtIn = true,
        rules = listOf(
            name("Chipolo"),
            glob("Chipolo*"),
            uuid("FE33"),
        ),
    )

    private fun pebblebee() = Fleet(
        id = "fleet-pebblebee",
        name = "Pebblebee / moto tag",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Pebblebee or Motorola moto tag item finder. A tag you clip to keys or a bag. A tag that leaves its name off still matches Bluetooth service FA25. That service does not say whether the tag is away from its owner. Find Hub and DULT stay on their own rows.",
        builtIn = true,
        rules = listOf(
            name("Pebblebee"),
            glob("Pebblebee*"),
            name("moto tag"),
            name("Moto Tag"),
            uuid("FA25"),
        ),
    )

    private fun findHub() = Fleet(
        id = "fleet-find-hub",
        name = "Google Find Hub",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Google Find Hub / Find My Device network tag (Chipolo, Pebblebee, moto tag, and other partners). Normal mode versus separated frames. Separated mode can hold a MAC about a day. Normal mode does not say the tag is with its owner. Addresses otherwise rotate. Pattern match, not that bag.",
        builtIn = true,
        decode = CatalogDecodes.findHub,
        rules = listOf(
            svcData("FEAA", "40"),
            svcData("FEAA", "41"),
        ),
    )

    private fun dultTracker() = Fleet(
        id = "fleet-dult",
        name = "DULT tracker",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "IETF DULT location-enabled advertisement (Detecting Unwanted Location Trackers). Chipolo, Pebblebee, moto tag, and other partner tags may dual-label. Near-owner vs separated is a bit in the payload. Separated mode can hold a MAC about a day. Pattern match, not that bag.",
        builtIn = true,
        decode = CatalogDecodes.dult,
        rules = listOf(
            svcAny("FCB2"),
        ),
    )

    private fun verkada() = Fleet(
        id = "fleet-verkada",
        name = "Verkada",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Verkada cloud camera, including LPR-capable bullets, on buildings and some public sites.",
        attentionNote = "Verkada cloud cameras, including LPR-capable bullets. Used on buildings and some public sites — video and sometimes plates. Name-only. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Verkada"),
            glob("Verkada*"),
        ),
    )

    private fun vigilant() = Fleet(
        id = "fleet-vigilant",
        name = "Motorola Vigilant",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Motorola Vigilant plate reader used by agencies and parking.",
        attentionNote = "Motorola Vigilant is LPR — plate readers used by agencies and parking. Name-only when advertised. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Vigilant Solutions"),
            name("Motorola Vigilant"),
            name("Vigilant"),
        ),
    )

    private fun eufy() = Fleet(
        id = "fleet-eufy",
        name = "eufy Security",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "eufy home camera or tag. Common in houses. Consumer camera, not a roadside pole.",
        builtIn = true,
        rules = listOf(
            name("eufy"),
            name("EufyCam"),
            glob("eufy*"),
            glob("Eufy*"),
        ),
    )

    private fun wyze() = Fleet(
        id = "fleet-wyze",
        name = "Wyze",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Wyze camera, light, or sensor. Very common consumer gear, not a roadside pole. The company id is Wyze's, or the name starts with Wyze.",
        builtIn = true,
        rules = listOf(
            name("WyzeCam"),
            name("Wyze"),
            glob("Wyze*"),
            bleMfg(0x0870),
        ),
    )

    private fun ring() = Fleet(
        id = "fleet-ring",
        name = "Ring",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Amazon Ring doorbell or camera. Common on houses. Consumer camera, not a roadside pole.",
        builtIn = true,
        rules = listOf(
            glob("Ring-*"),
            name("Ring Doorbell"),
            name("Ring Camera"),
            name("Ring Setup"),
        ),
    )

    private fun arlo() = Fleet(
        id = "fleet-arlo",
        name = "Arlo",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Arlo home camera or its base-station Wi-Fi. Consumer camera, not a roadside pole. Renamed SSIDs still hit on the board vendor.",
        builtIn = true,
        rules = listOf(
            name("Arlo"),
            glob("Arlo*"),
            glob("ARLO_VMB_*"),
        ) + ApVendorOuis.ARLO.map { oui(it) },
    )

    private fun nest() = Fleet(
        id = "fleet-nest",
        name = "Nest",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Google Nest home camera. Consumer camera, not the Nest thermostat row.",
        builtIn = true,
        rules = listOf(
            name("Nestcam"),
            name("Nest Cam"),
            name("Nest-Hello"),
            glob("Nest-*"),
        ),
    )

    private fun nestThermostat() = Fleet(
        id = "fleet-nest-thermostat",
        name = "Nest Thermostat",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.THERMOSTAT,
        matchAny = true,
        notes = "Nest thermostat. Temperature sensors on some generations can hit this too. Not a Nest camera.",
        builtIn = true,
        rules = listOf(
            mfg(0x01B5),
            bleName("Nest Thermostat"),
            bleGlob("Nest Thermostat*"),
        ),
    )

    private fun nestWeave() = Fleet(
        id = "fleet-nest-weave",
        name = "Nest Weave",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Nest Protect, thermostat, or other Weave-over-BLE home device. Randomized address. Decoded fields can show product and pairing.",
        builtIn = true,
        decode = CatalogDecodes.nestWeave,
        rules = listOf(
            uuid("FEAF"),
            uuid("FEB0"),
        ),
    )

    private fun ecobee() = Fleet(
        id = "fleet-ecobee",
        name = "ecobee",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.THERMOSTAT,
        matchAny = true,
        notes = "ecobee thermostat. Room sensors can hit the same row. Premium uses BLE for setup / Spotify.",
        builtIn = true,
        rules = listOf(
            mfg(0x07D6),
            bleName("ecobee"),
            bleGlob("ecobee*"),
            bleGlob("ecoBee*"),
        ),
    )

    private fun sensi() = Fleet(
        id = "fleet-sensi",
        name = "Sensi",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.THERMOSTAT,
        matchAny = true,
        notes = "Sensi thermostat in BLE setup.",
        builtIn = true,
        rules = listOf(
            bleName("Sensi"),
            bleGlob("Sensi*"),
        ),
    )

    private fun honeywellHome() = Fleet(
        id = "fleet-honeywell-home",
        name = "Honeywell Home",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.THERMOSTAT,
        matchAny = true,
        notes = "Honeywell Home / Lyric / Resideo thermostat (including Amazon Smart Thermostat). A setup Wi-Fi name is NewThermostat_ plus six characters. Not Honeywell industrial or smoke gear. T9/T10 room sensors are 900 MHz, not BLE.",
        builtIn = true,
        rules = listOf(
            bleName("Honeywell Home"),
            bleGlob("Honeywell Home*"),
            bleName("Lyric Thermostat"),
            bleGlob("Lyric T*"),
            bleName("Amazon Smart Thermostat"),
            bleGlob("Amazon Smart Thermostat*"),
            wifiGlob("NewThermostat_??????"),
        ),
    )

    private fun haiku() = Fleet(
        id = "fleet-haiku",
        name = "Haiku Fan",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Big Ass Fans Haiku or Mammoth ceiling fan.",
        builtIn = true,
        rules = listOf(
            uuid("E0FC1000-1FB1-4168-96DF-B3F057A86E01"),
            bleName("Haiku Fan"),
            bleGlob("Haiku Fan*"),
            bleName("Mammoth Fan"),
            bleGlob("Mammoth Fan*"),
        ),
    )

    private fun tuya() = Fleet(
        id = "fleet-tuya",
        name = "Tuya",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Tuya plug, light, camera, or sensor. Dense in some apartments. Decoded fields can show whether it is bound. A setup Wi-Fi name is SmartLife- or SmartLife_ plus four characters. That name is only on during pairing.",
        builtIn = true,
        decode = CatalogDecodes.tuya,
        rules = listOf(
            mfg(0x07D0),
            uuid("FD50"),
            bleName("TUYA"),
            bleGlob("TUYA*"),
            bleGlob("Tuya*"),
            wifiGlob("SmartLife-????"),
            wifiGlob("SmartLife_????"),
        ),
    )

    private fun seos() = Fleet(
        id = "fleet-seos",
        name = "ASSA ABLOY",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "ASSA ABLOY / HID Seos or Yale access credential. Phones on HID Mobile Access can advertise a Seos name.",
        builtIn = true,
        rules = listOf(
            mfg(0x012E),
            mfg(0x0124),
            mfg(0x0BDE),
            uuid("FCBF"),
            uuid("00009800-0000-1000-8000-00177A000002"),
            bleName("Seos"),
            bleName("Yale"),
            bleGlob("Yale*"),
        ),
    )

    private fun augustLock() = Fleet(
        id = "fleet-august",
        name = "August",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "August smart lock (now ASSA-owned). Door lock, not a camera.",
        builtIn = true,
        rules = listOf(
            mfg(0x01D1),
            uuid("FE24"),
            bleName("August"),
            bleGlob("August*"),
        ),
    )

    private fun schlage() = Fleet(
        id = "fleet-schlage",
        name = "Schlage",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Schlage / Allegion smart lock (Encode and similar).",
        builtIn = true,
        rules = listOf(
            mfg(0x013B),
            uuid("FCF4"),
            bleName("Schlage"),
            bleGlob("Schlage*"),
            bleGlob("SCHLAGE*"),
        ),
    )

    private fun nuki() = Fleet(
        id = "fleet-nuki",
        name = "Nuki",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Nuki smart lock or opener (retrofit on a European cylinder).",
        builtIn = true,
        rules = listOf(
            uuid("A92EE000-5501-11E4-916C-0800200C9A66"),
            uuid("A92EE100-5501-11E4-916C-0800200C9A66"),
            uuid("A92EE200-5501-11E4-916C-0800200C9A66"),
            uuid("A92EE300-5501-11E4-916C-0800200C9A66"),
            uuid("A92AE200-5501-11E4-916C-0800200C9A66"),
            bleName("Nuki"),
            bleGlob("Nuki*"),
        ),
    )

    private fun salto() = Fleet(
        id = "fleet-salto",
        name = "SALTO",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "SALTO commercial access lock or reader.",
        builtIn = true,
        rules = listOf(
            mfg(0x0199),
            bleName("SALTO"),
            bleGlob("SALTO*"),
            bleGlob("Salto*"),
        ),
    )

    private fun dormakaba() = Fleet(
        id = "fleet-dormakaba",
        name = "dormakaba",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "dormakaba, Saflok, or Oracode hotel / commercial lock.",
        builtIn = true,
        rules = listOf(
            mfg(0x0C64),
            bleName("dormakaba"),
            bleGlob("dormakaba*"),
            bleName("Saflok"),
            bleGlob("Saflok*"),
            bleName("Oracode"),
            bleGlob("Oracode*"),
        ),
    )

    private fun lockly() = Fleet(
        id = "fleet-lockly",
        name = "Lockly",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Lockly smart lock, usually while in BLE setup.",
        builtIn = true,
        rules = listOf(
            bleName("LOCKLY"),
            bleGlob("LOCKLY*"),
            bleGlob("Lockly*"),
        ),
    )

    private fun kevo() = Fleet(
        id = "fleet-kevo",
        name = "Kevo",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Kwikset Kevo smart lock.",
        builtIn = true,
        rules = listOf(
            mfg(0x015E),
            bleName("Unikey"),
            bleGlob("Unikey*"),
            bleName("Kevo"),
            bleGlob("Kevo*"),
        ),
    )

    private fun masterLock() = Fleet(
        id = "fleet-master-lock",
        name = "Master Lock",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Master Lock Bluetooth padlock.",
        builtIn = true,
        rules = listOf(
            mfg(0x014B),
            bleName("Master Lock"),
            bleGlob("Master Lock*"),
        ),
    )

    private fun igloohome() = Fleet(
        id = "fleet-igloohome",
        name = "igloohome",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "igloohome keybox or smart lock.",
        builtIn = true,
        rules = listOf(
            mfg(0x05BA),
            bleName("igloohome"),
            bleGlob("igloohome*"),
            bleGlob("Igloohome*"),
        ),
    )

    private fun tedee() = Fleet(
        id = "fleet-tedee",
        name = "Tedee",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Tedee retrofit smart lock.",
        builtIn = true,
        rules = listOf(
            mfg(0x0725),
            bleName("Tedee"),
            bleGlob("Tedee*"),
        ),
    )

    private fun paxton() = Fleet(
        id = "fleet-paxton",
        name = "Paxton",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Paxton / Net2 door reader or access panel.",
        builtIn = true,
        rules = listOf(
            mfg(0x0196),
            bleName("Paxton"),
            bleGlob("Paxton*"),
            bleName("Net2"),
            bleGlob("Net2*"),
        ),
    )

    private fun kwikset() = Fleet(
        id = "fleet-kwikset",
        name = "Kwikset",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Kwikset smart lock. Kevo has its own row.",
        builtIn = true,
        rules = listOf(
            bleName("Kwikset"),
            bleGlob("Kwikset*"),
        ),
    )

    private fun myq() = Fleet(
        id = "fleet-myq",
        name = "myQ",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Chamberlain myQ garage-door hub.",
        builtIn = true,
        rules = listOf(
            mfg(0x0878),
            uuid("26D91A37-C279-4D0F-96A1-532CE41CE0F6"),
            bleName("MyQ"),
            bleGlob("MyQ-*"),
        ),
    )

    private fun chevroletHotspot() = Fleet(
        id = "fleet-chevrolet",
        name = "Chevrolet hotspot",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Chevrolet in-car hotspot (myChevrolet). Cadillac / GMC / Buick are the GM hotspot row. Not a dealer.",
        builtIn = true,
        rules = listOf(
            wifiName("myChevrolet"),
            wifiGlob("myChevrolet*"),
        ),
    )

    private fun uconnect() = Fleet(
        id = "fleet-uconnect",
        name = "Uconnect",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Stellantis Uconnect in-car hotspot (Chrysler, Jeep, Ram, Dodge, Fiat). BSSID often randomized.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Uconnect*"),
            wifiName("Uconnect"),
        ),
    )

    private fun carPlay() = Fleet(
        id = "fleet-carplay",
        name = "CarPlay",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "In-car CarPlay / Alpine head-unit hotspot. A Wi-Fi name can start with Sony XAV-AX, Pioneer DMH-W, or JVC KW-Z. Factory name from the dash, not an ISP.",
        builtIn = true,
        rules = listOf(
            wifiGlob("CarPlay*"),
            wifiName("CarPlay"),
            wifiGlob("XAV-AX*"),
            wifiGlob("DMH-W*"),
            wifiGlob("KW-Z*"),
        ),
    )

    private fun carlink() = Fleet(
        id = "fleet-carlink",
        name = "CARLINK",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Aftermarket CarPlay / Android Auto adapter hotspot (CARLINK- or CARLINK_). Head-unit dongle, not the car's own modem.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("CARLINK-??????"),
                wifiGlob("CARLINK_*"),
            ),
            listOf("CC:57:63", "68:8F:C9"),
        ),
    )

    private fun rivian() = Fleet(
        id = "fleet-rivian",
        name = "Rivian",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Rivian phone-as-key, camp speaker, or sensor. Phones can advertise Rivian Sensor.",
        builtIn = true,
        rules = listOf(
            mfg(0x0941),
            bleName("Rivian"),
            bleGlob("Rivian*"),
        ),
    )

    private fun govee() = Fleet(
        id = "fleet-govee",
        name = "Govee",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Govee light or hygrometer. Lights usually only send a name; hygrometers can decode temp / humidity / battery below. A Bluetooth name that starts with GV5111 is a hygrometer. A Bluetooth name that starts with GVH7126 is an air purifier.",
        builtIn = true,
        decode = CatalogDecodes.govee,
        rules = listOf(
            bleName("Govee"),
            bleGlob("Govee*"),
            bleGlob("GBK_*"),
            bleGlob("ihoment_*"),
            bleGlob("GV5108*"),
            bleGlob("GV5111*"),
            bleGlob("GVH5*"),
            bleGlob("GVH5075*"),
            bleGlob("GVH6*"),
            bleGlob("GVH7126*"),
        ),
    )

    private fun hpPrinter() = Fleet(
        id = "fleet-hp",
        name = "HP",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "HP home/office printer (ENVY, HP-Print, DIRECT-HP) or the U27 4K wireless monitor. The monitor Bluetooth name is HP U27 4K W plus four characters. A renamed monitor does not match. Office noise. Not HPE Aruba campus Wi-Fi.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                mfg(0x0065),
                uuid("FE78"),
                bleName("ENVY"),
                bleGlob("ENVY*"),
                bleGlob("HP U27 4K W????"),
                wifiGlob("HP-Print*"),
                wifiGlob("DIRECT-*-HP *"),
            ),
            ApVendorOuis.HPINC,
        ),
    )

    private fun mercedesMbux() = Fleet(
        id = "fleet-mbux",
        name = "Mercedes MBUX",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Mercedes MBUX or MB Hotspot in-car Wi-Fi. Factory name from the car.",
        builtIn = true,
        rules = listOf(
            mfg(0x017C),
            bleName("Mercedes"),
            wifiName("MBUX"),
            wifiGlob("MBUX*"),
            wifiGlob("MB Hotspot*"),
        ),
    )

    private fun motive() = Fleet(
        id = "fleet-motive",
        name = "Motive",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Motive (KeepTruckin) electronic logging device / fleet Wi-Fi in a truck. A Bluetooth name that starts with AABL or ADBV32, or ADBV52JG plus six characters, is a Vehicle Gateway serial. That name is only seen while the gateway advertises it.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Motive *"),
            wifiGlob("Motive_*"),
            wifiGlob("Motive Hotspot*"),
            wifiGlob("KeepTruckin*"),
            bleGlob("AABL*"),
            bleGlob("ADBV32*"),
            bleGlob("ADBV52JG??????"),
        ),
    )

    private fun peopleNet() = Fleet(
        id = "fleet-peoplenet",
        name = "PeopleNet",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "PeopleNet truck ELD / fleet Wi-Fi. Separate from Motive.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("PNet*"),
            ),
            ApVendorOuis.PEOPLENET,
        ),
    )

    private fun goodyearTpms() = Fleet(
        id = "fleet-goodyear",
        name = "Goodyear TPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Goodyear intelligent-tire BLE, not the 315/433 MHz valve-stem TPMS in most cars. Pattern match, not that car. Temperature and pressure are a best guess from reverse engineering and may not be fully accurate.",
        builtIn = true,
        decode = CatalogDecodes.goodyear,
        rules = listOf(
            mfg(0x0B99),
        ),
    )

    private fun schraderTpms() = Fleet(
        id = "fleet-schrader",
        name = "Schrader TPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Schrader aftermarket BLE TPMS (AirCheck, trailer, RV). Not the 315/433 MHz factory stems.",
        builtIn = true,
        rules = listOf(
            mfg(0x0601),
        ),
    )

    private fun pacificTpms() = Fleet(
        id = "fleet-pacific-tpms",
        name = "Pacific TPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Pacific Industrial OEM tire electronics. BLE TPMS on some newer vehicles.",
        builtIn = true,
        rules = listOf(
            mfg(0x0E32),
        ),
    )

    private fun hufTpms() = Fleet(
        id = "fleet-huf",
        name = "Huf",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Huf tire sensor or vehicle access (door handle / PEPS). Not only a valve stem.",
        builtIn = true,
        rules = listOf(
            mfg(0x070A),
        ),
    )

    private fun foboTpms() = Fleet(
        id = "fleet-fobo",
        name = "FOBO TPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "FOBO aftermarket BLE tire-pressure sensor. Motorcycle or car. Pattern match, not that vehicle.",
        builtIn = true,
        rules = listOf(
            mfg(0x0127),
            uuid("00EE"),
            bleName("FOBO"),
            bleGlob("FOBO*"),
        ),
    )

    private fun aftermarketTpms() = Fleet(
        id = "fleet-tpms-ble",
        name = "Aftermarket TPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Aftermarket BLE valve-cap tire sensor (TPMS1 / FBB0 family). A Bluetooth name that starts with TPMS, service FBB0, or manufacturer data that starts with 80EACA, 81EACA, 82EACA, or 83EACA on TomTom's company id. Decoded fields can show wheel, pressure, temperature, battery, and alarm. Pattern match, not that vehicle.",
        builtIn = true,
        decode = CatalogDecodes.tpmsAftermarket,
        rules = listOf(
            bleGlob("TPMS*"),
            uuid("FBB0"),
            bleMfgData(0x0100, "80EACA"),
            bleMfgData(0x0100, "81EACA"),
            bleMfgData(0x0100, "82EACA"),
            bleMfgData(0x0100, "83EACA"),
        ),
    )

    private fun sytpms() = Fleet(
        id = "fleet-sytpms",
        name = "SYTPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "SYTPMS / BR bicycle or scooter BLE tire sensor. Decoded fields can show gauge pressure, temperature, battery, and motion. Pattern match, not that vehicle.",
        builtIn = true,
        decode = CatalogDecodes.sytpms,
        rules = listOf(
            bleGlob("BR"),
            uuid("27A5"),
        ),
    )

    private fun tireCheck() = Fleet(
        id = "fleet-tirecheck",
        name = "TireCheck",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "TireCheck BLE tire-pressure sensor. Pattern match, not that vehicle.",
        builtIn = true,
        rules = listOf(
            mfg(0x0BA2),
            bleName("TireCheck"),
            bleGlob("TireCheck*"),
        ),
    )

    private fun tpmsService() = Fleet(
        id = "fleet-tpms-service",
        name = "TPMS service",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Bluetooth SIG Tire Pressure Monitoring System service. Any sensor that advertises that standard service. Pressure and temperature follow that published advertisement. Pressure is absolute, in kilopascals. Temperature is in degrees Celsius.",
        builtIn = true,
        rules = listOf(
            uuid("1860"),
        ),
    )

    private fun ruuvi() = Fleet(
        id = "fleet-ruuvi",
        name = "Ruuvi",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Ruuvi broadcast sensor tag (temp / humidity / pressure / motion). Decoded fields on this page parse the sensor payload.",
        builtIn = true,
        decode = CatalogDecodes.ruuvi,
        rules = listOf(
            mfg(0x0499),
            bleName("Ruuvi"),
            bleGlob("Ruuvi*"),
        ),
    )

    private fun blueMaestro() = Fleet(
        id = "fleet-bluemaestro",
        name = "Blue Maestro",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Blue Maestro Tempo Disc temperature / humidity logger. Decoded fields can show version, battery, and temperature.",
        builtIn = true,
        decode = CatalogDecodes.blueMaestro,
        rules = listOf(
            mfg(0x0133),
        ),
    )

    private fun sensorPush() = Fleet(
        id = "fleet-sensorpush",
        name = "SensorPush",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "SensorPush temperature / humidity logger.",
        builtIn = true,
        rules = listOf(
            uuid("EF090000-11D6-42BA-93B8-9DD7EC090AA9"),
            uuid("EF090000-11D6-42BA-93B8-9DD7EC090AB0"),
            bleName("SensorPush"),
            bleGlob("SensorPush*"),
        ),
    )

    private fun samsara() = Fleet(
        id = "fleet-samsara",
        name = "Samsara",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Samsara fleet tracker or vehicle Wi-Fi. Truck / van telematics, adjacent to Motive. Service FCE5 matches. The address stays a Wi-Fi rule.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                mfg(0x0B6B),
                uuid("FCE5"),
                bleName("Samsara"),
                bleGlob("Samsara*"),
                wifiGlob("Samsara*"),
            ),
            ApVendorOuis.SAMSARA,
        ),
    )

    private fun tapo() = Fleet(
        id = "fleet-tapo",
        name = "Tapo",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "TP-Link Tapo home camera. Consumer camera, not a roadside pole.",
        builtIn = true,
        rules = listOf(
            name("Tapo"),
            glob("Tapo*"),
        ),
    )

    private fun reolink() = Fleet(
        id = "fleet-reolink",
        name = "Reolink",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Reolink home / small-business camera. Consumer camera, not a roadside pole.",
        builtIn = true,
        rules = listOf(
            name("Reolink"),
            glob("Reolink*"),
        ),
    )

    private fun ezviz() = Fleet(
        id = "fleet-ezviz",
        name = "EZVIZ",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "A name that starts with EZVIZ_ is the setup access point. The characters after the underscore are a serial, not a model. It is a home camera, and that access point is often off.",
        builtIn = true,
        rules = listOf(wifiGlob("EZVIZ_*")),
    )

    private fun hikvision() = Fleet(
        id = "fleet-hikvision",
        name = "Hikvision",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Hikvision camera. Common on commercial CCTV and some public poles. A Wi-Fi name that starts with HAP_ is the setup hotspot, and it is often off.",
        attentionNote = "Hikvision cameras. Common on commercial CCTV and some public poles. A Wi-Fi name that starts with HAP_ is the setup hotspot. The word Hikvision is the other hit. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Hikvision"),
            name("HIKVISION"),
            glob("Hikvision*"),
            wifiGlob("HAP_*"),
        ),
    )

    private fun vigi() = Fleet(
        id = "fleet-vigi",
        name = "VIGI",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "TP-Link VIGI camera. A Wi-Fi name that starts with VIGI_IPC_ is the setup hotspot, and it is often off. Tapo stays on Tapo.",
        attentionNote = "TP-Link VIGI cameras. Commercial CCTV. A Wi-Fi name that starts with VIGI_IPC_ is the setup hotspot, and it is often off. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            wifiGlob("VIGI_IPC_*"),
        ),
    )

    private fun dahua() = Fleet(
        id = "fleet-dahua",
        name = "Dahua",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Dahua camera. Common on commercial CCTV and some public poles.",
        attentionNote = "Dahua cameras. Common on commercial CCTV and some public poles. Name-only. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Dahua"),
            name("DAHUA"),
            glob("Dahua*"),
        ),
    )

    private fun meshtastic() = Fleet(
        id = "fleet-meshtastic",
        name = "Meshtastic",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "Meshtastic LoRa mesh node. Off-grid text/location radios, not cellular. A renamed node matches service UUID 6BA1B218-15A8-461F-9FA8-5DCAE273EAFD.",
        builtIn = true,
        rules = listOf(
            name("Meshtastic"),
            glob("Meshtastic*"),
            glob("Meshtastic_*"),
            uuid("6BA1B218-15A8-461F-9FA8-5DCAE273EAFD"),
        ),
    )

    private fun helium() = Fleet(
        id = "fleet-helium",
        name = "Helium",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "Helium / LoRaWAN hotspot when it advertises a name.",
        builtIn = true,
        rules = listOf(
            name("Helium"),
            glob("Helium*"),
        ),
    )

    private fun meshCore() = Fleet(
        id = "fleet-meshcore",
        name = "MeshCore",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "MeshCore LoRa companion radio. Off-grid text/location, not cellular. Name-only — Nordic UART UUID is every ESP32 serial board and is not this row.",
        builtIn = true,
        rules = listOf(
            bleName("MeshCore"),
            bleGlob("MeshCore*"),
        ),
    )

    private fun bitchat() = Fleet(
        id = "fleet-bitchat",
        name = "Bitchat",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "Bitchat BLE mesh chat between nearby phones. Matches the mainnet service advertisement, so a renamed phone still matches. Pattern match, not that person.",
        builtIn = true,
        rules = listOf(
            uuid("f47b5e2d-4a9e-4c5a-9b3f-8e1d2c3a4b5c"),
        ),
    )

    private fun goTenna() = Fleet(
        id = "fleet-gotenna",
        name = "goTenna",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "goTenna Mesh or Pro companion radio. Pairs over BLE; the mesh itself is UHF and Fieldwatch cannot hear it. Pro is sold to agencies. Pattern match, not that operator.",
        builtIn = true,
        rules = listOf(
            uuid("1276aaee-df5e-11e6-bf01-fe55135034f3"),
            uuid("f0abaaee-ebfa-f96f-28da-076c35a521db"),
            bleName("goTenna"),
            bleGlob("goTenna*"),
            bleGlob("gotenna*"),
        ),
    )

    private fun senseCap() = Fleet(
        id = "fleet-sensecap",
        name = "SenseCAP",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "Seeed SenseCAP LoRaWAN / Helium indoor gateway setup AP (SenseCAP_XXXXXX). Quiet once it is on Ethernet. Helium-named units can also hit the Helium row.",
        builtIn = true,
        rules = listOf(
            wifiName("SenseCAP"),
            wifiGlob("SenseCAP*"),
            wifiGlob("SenseCAP_*"),
        ),
    )

    private fun rakWisGate() = Fleet(
        id = "fleet-rak-wisgate",
        name = "RAK WisGate",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "RAKwireless WisGate LoRaWAN gateway setup AP (RAK7268_XXXX and similar). Quiet once it is on Ethernet.",
        builtIn = true,
        rules = listOf(
            wifiGlob("RAK7*"),
            wifiGlob("RAK7268*"),
            wifiGlob("RAK7249*"),
            wifiGlob("RAK7289*"),
            wifiGlob("RAK7391*"),
            name("WisGate"),
            glob("WisGate*"),
        ),
    )

    private fun icomId52() = Fleet(
        id = "fleet-icom-id52",
        name = "Icom ID-52",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Icom ID-52 or ID-52 Plus. The Bluetooth name is ICOM BT(ID-52) while the radio is waiting to pair. This phone does not hear the voice channel. A renamed radio does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("ICOM BT(ID-52)"),
        ),
    )

    private fun icomIc705() = Fleet(
        id = "fleet-icom-ic705",
        name = "Icom IC-705",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Icom IC-705 portable HF/VHF/UHF transceiver. The Bluetooth name is ICOM BT(IC-705) while the radio's Bluetooth is on. In Wi-Fi access point mode its network is named IC-705 by default. This phone does not hear the voice channel. A renamed radio or network does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("ICOM BT(IC-705)"),
            wifiGlob("IC-705"),
        ),
    )

    private fun icomId5200() = Fleet(
        id = "fleet-icom-id5200",
        name = "Icom ID-5200",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Icom ID-5200 VHF/UHF D-STAR mobile radio. The Bluetooth name is ICOM BT(ID-5200) while the radio's Bluetooth is on. This phone does not hear the voice channel. A renamed radio does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("ICOM BT(ID-5200)"),
        ),
    )

    private fun icomUt137() = Fleet(
        id = "fleet-icom-ut137",
        name = "Icom UT-137",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Icom UT-137 Bluetooth unit fitted inside an ID-4100 mobile radio. Its Bluetooth name is ICOM BT-003. This phone does not hear the voice channel. A renamed unit does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("ICOM BT-003"),
        ),
    )

    /**
     * Bluetooth on these microphones is the audio link, not a setup step.
     * This phone still only hears a Low Energy advertisement of the name.
     */
    private const val RADIO_MIC_HEARD =
        "That Bluetooth link is how the microphone works. This phone hears a Low Energy advertisement of that name. A name that only appears on the Classic link stays quiet. A renamed microphone does not match."

    private fun radioMic(id: String, name: String, opener: String, pattern: String) = Fleet(
        id = id,
        name = name,
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "$opener $RADIO_MIC_HEARD",
        builtIn = true,
        rules = listOf(bleGlob(pattern)),
    )

    private fun icomVs3() = radioMic(
        "fleet-icom-vs3",
        "Icom VS-3",
        "Icom VS-3 wireless microphone. The radio lists it as ICOM BT-002.",
        "ICOM BT-002",
    )

    private fun yaesuSsmBt10() = radioMic(
        "fleet-yaesu-ssm-bt10",
        "Yaesu SSM-BT10",
        "Yaesu SSM-BT10 wireless microphone. The radio lists it as SSM-BT10.",
        "SSM-BT10",
    )

    private fun yaesuSsmBt20() = radioMic(
        "fleet-yaesu-ssm-bt20",
        "Yaesu SSM-BT20",
        "Yaesu SSM-BT20 wireless microphone. The radio lists it as SSM-BT20.",
        "SSM-BT20",
    )

    private fun kenwoodKhs55Bt() = radioMic(
        "fleet-kenwood-khs-55bt",
        "Kenwood KHS-55BT",
        "Kenwood KHS-55BT wireless microphone. The radio lists it as KHS-55BT.",
        "KHS-55BT",
    )

    private fun kenwoodKhs56Bt() = radioMic(
        "fleet-kenwood-khs-56bt",
        "Kenwood KHS-56BT",
        "Kenwood KHS-56BT wireless microphone. The radio lists it as KHS-56BT followed by a four-digit code.",
        "KHS-56BT*",
    )

    private fun vgcBhm88() = radioMic(
        "fleet-vgc-bhm-88",
        "VGC BHM-88",
        "VGC BHM-88 wireless microphone for a handheld radio. The published name is BHM-88.",
        "BHM-88",
    )

    private fun benshiRadio() = Fleet(
        id = "fleet-benshi-radio",
        name = "Benshi radio",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Benshi-platform amateur radio sold as BTECH, Radioddity, or Vero. The Bluetooth name is UV-PRO, UV-50PRO, GA-5WB, VR-N75, VR-N76, VR-N7500, VR-N7600, or DB50-B. This phone hears a Low Energy advertisement of that exact name. A renamed radio does not match. This phone does not hear the voice channel.",
        builtIn = true,
        rules = listOf(
            bleGlob("UV-PRO"),
            bleGlob("UV-50PRO"),
            bleGlob("GA-5WB"),
            bleGlob("VR-N75"),
            bleGlob("VR-N76"),
            bleGlob("VR-N7500"),
            bleGlob("VR-N7600"),
            bleGlob("DB50-B"),
        ),
    )

    private fun blePttButton() = Fleet(
        id = "fleet-ble-ptt-button",
        name = "BLE PTT button",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Wireless push-to-talk button for a phone app such as Zello or WAVE. Pryme, MobilitySound, and similar buttons advertise PTT-Z, PTT-AZ, or PTT-Z01. That Low Energy link is how the button works. A renamed button does not match. A button that is already connected may stay quiet.",
        builtIn = true,
        rules = listOf(
            bleGlob("PTT-Z"),
            bleGlob("PTT-AZ"),
            bleGlob("PTT-Z01"),
        ),
    )

    private fun bleKissTnc() = Fleet(
        id = "fleet-ble-kiss-tnc",
        name = "BLE KISS TNC",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Packet-radio modem (KISS TNC) or a radio with a TNC built in, offering the BLE KISS service to a phone APRS or Winlink app. Mobilinkd TNC3 and TNC4, PicoAPRS, B.B. Link, LoRa APRS trackers, and some handheld radios use it. A computer or small board running a KISS bridge can advertise it too. Matches the service, so a renamed device still matches. Most stop advertising while an app is connected. This phone does not hear the radio channel.",
        builtIn = true,
        rules = listOf(
            bleUuid("00000001-ba2a-46c9-ae49-01b0961f68bb"),
        ),
    )

    private fun codaPttButton() = Fleet(
        id = "fleet-coda-ptt-button",
        name = "Blu-PTT button",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Wireless push-to-talk button for a phone app such as ESChat, ProPTT2, or Sonoran Radio. Blu-PTT and other Coda-compatible buttons advertise this Bluetooth service, so a renamed button still matches. That Low Energy link is how the button works. A button that is already connected may stay quiet. Some buttons advertise only a name and are missed.",
        builtIn = true,
        rules = listOf(
            bleUuid("2320ae58-8394-4652-95f7-0a872ac0958f"),
        ),
    )

    private fun ainaSmartButton() = Fleet(
        id = "fleet-aina-smart-button",
        name = "AINA PTT Smart Button",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "AINA PTT Smart Button, a wireless push-to-talk button for phone PTT apps such as ESChat. Its Bluetooth Low Energy name is ASB followed by a six-character code, for example ASB99C2F0. That Low Energy link is how the button works. A button that is already connected may stay quiet.",
        builtIn = true,
        rules = listOf(
            bleGlob("ASB??????"),
        ),
    )

    private fun tidradioTdH9() = Fleet(
        id = "fleet-tidradio-td-h9",
        name = "TIDRADIO TD-H9",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "TIDRADIO TD-H9 handheld radio. Its Bluetooth Low Energy name starts with TD-H9, often followed by a dash and four digits. Bluetooth is how the radio is programmed from a phone or browser. This phone does not hear the voice channel. A renamed radio does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("TD-H9*"),
        ),
    )

    private fun wirelessCpsRadio() = Fleet(
        id = "fleet-wireless-cps-radio",
        name = "Walkie-talkie (wireless programming)",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.TWO_WAY,
        matchAny = true,
        notes = "Handheld radio with phone programming (Wireless CPS) switched on, such as a Baofeng UV-5R Mini. It advertises the generic Bluetooth name walkie-talkie. The name does not say which brand or model. This phone does not hear the voice channel. The name appears when Wireless CPS is switched on.",
        builtIn = true,
        rules = listOf(
            bleGlob("walkie-talkie"),
        ),
    )

    private fun genetec() = Fleet(
        id = "fleet-genetec",
        name = "Genetec AutoVu",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Genetec AutoVu parking or roadside plate reader.",
        attentionNote = "Genetec AutoVu is municipal / parking ALPR — reads plates at lots and roadside. Name-only when advertised. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Genetec"),
            name("AutoVu"),
            glob("Genetec*"),
            glob("AutoVu*"),
        ),
    )

    private fun blueToadSpectra() = Fleet(
        id = "fleet-bluetoad",
        name = "BlueTOAD Spectra",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Iteris roadside Bluetooth travel-time reader (Vantage Velocity, now BlueTOAD Spectra / Spectra CV). Samples phones, headsets, and in-car Bluetooth as vehicles pass; matching the same ID at two points gives speed. About 100 m. A sample, not a full count. Quiet or Ethernet-only cabinets may not advertise. Spectra CV also uses 5.9 GHz C-V2X, which Fieldwatch cannot hear. IEEE Iteris OUI can also hit other Iteris roadside kit. Pattern match, not that cabinet.",
        builtIn = true,
        rules = listOf(
            // IEEE MA-L registered to Iteris, Inc.
            oui("00:14:7B"),
            name("BlueTOAD"),
            glob("BlueTOAD*"),
            name("Vantage Velocity"),
            glob("VantageVelocity*"),
            glob("Vantage-Velocity*"),
            name("Spectra CV"),
            glob("SpectraCV*"),
            glob("Spectra-CV*"),
            name("TrafficCast"),
            glob("TrafficCast*"),
            name("VantageARGUS"),
            glob("VantageARGUS*"),
            name("BlueARGUS"),
            glob("BlueARGUS*"),
        ),
    )

    private fun blipTrack() = Fleet(
        id = "fleet-bliptrack",
        name = "BlipTrack",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "BLIP Systems BlipTrack roadside Bluetooth/Wi-Fi travel-time sensor. Same job as BlueTOAD Spectra: samples passing phones and in-car radios at two points for speed. Quiet or Ethernet-only cabinets may not advertise. Pattern match, not that cabinet.",
        builtIn = true,
        rules = listOf(
            // IEEE MA-L registered to BLIP Systems
            oui("00:0E:A5"),
            name("BlipTrack"),
            glob("BlipTrack*"),
            name("BLIP Systems"),
            glob("BLIP-Track*"),
        ),
    )

    private fun hanwhaWisenet() = Fleet(
        id = "fleet-hanwha-wisenet",
        name = "Hanwha Wisenet",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Hanwha Vision / Wisenet camera (ex-Samsung Techwin). Common on commercial CCTV and some public poles.",
        attentionNote = "Hanwha Vision / Wisenet cameras. Common on commercial CCTV and some public poles. A *_WISENET setup SSID is the stronger hit; IEEE 00:09:18 is Samsung Techwin. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            oui("00:09:18"),
            name("Wisenet"),
            glob("Wisenet*"),
            glob("*_WISENET"),
            glob("*WISENET*"),
            name("Hanwha"),
            glob("Hanwha*"),
        ),
    )

    private fun uniview() = Fleet(
        id = "fleet-uniview",
        name = "Uniview",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Uniview / UNV / Uniarch camera. Common on commercial CCTV and some public poles.",
        attentionNote = "Uniview / UNV cameras. Common on commercial CCTV and some public poles. IEEE Zhejiang Uniview OUIs or a Uniview / UNV- name. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = buildList {
            listOf(
                "14:BA:88", "48:EA:63", "6C:F1:7E", "88:26:3F", "C4:79:05",
            ).forEach { add(oui(it)) }
            add(name("Uniview"))
            add(glob("Uniview*"))
            add(glob("UNV-*"))
            add(name("Uniarch"))
            add(glob("Uniarch*"))
        },
    )

    private fun rhombus() = Fleet(
        id = "fleet-rhombus",
        name = "Rhombus",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Rhombus cloud camera. BLE is loudest when the camera is unregistered or offline.",
        attentionNote = "Rhombus cloud cameras on buildings and some public sites. IEEE CC:47:BD or a Rhombus name. BLE often only while unregistered or offline. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            oui("CC:47:BD"),
            name("Rhombus"),
            glob("Rhombus*"),
        ),
    )

    private fun rekor() = Fleet(
        id = "fleet-rekor",
        name = "Rekor",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Rekor highway or transit plate reader.",
        attentionNote = "Rekor is highway / transit ALPR — reads plates on roads and at checkpoints. Name-only. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Rekor"),
            glob("Rekor*"),
        ),
    )

    private fun axon() = Fleet(
        id = "fleet-axon",
        name = "Axon",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Axon body-worn camera or fixed ALPR, in-car system, dock, or TASER. Quiet or LTE-only units will not appear.",
        attentionNote = "Axon body-worn or fixed ALPR, in-car (Fleet), dock, or TASER gear. IEEE OUI 00:25:DF is Axon Enterprise and is shared by body cameras and fixed readers. Body 3/4 often advertise BLE on that public OUI while worn. A name like Axon Body is a pattern, not that officer. A service payload with BWCDEVICE is on this same row, so that text alone is not a body camera. Quiet or LTE-only units will not appear. The word Axon also hits some ZTE phones. Look with your eyes. Not identity.",
        builtIn = true,
        rules = listOf(
            oui("00:25:DF"),
            name("Axon Fleet"),
            name("Axon Body"),
            name("Axon Dock"),
            glob("Axon*"),
            uuid("FE6B"),
            uuid("FE6C"),
            uuid("FC81"),
            mfg(0x034D),
            svcContainsAscii("BWCDEVICE"),
        ),
    )

    private fun watchGuardVideo() = Fleet(
        id = "fleet-watchguard",
        name = "WatchGuard Video",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "WatchGuard Video body-worn or in-car camera (now Motorola). Not the WatchGuard firewall company. Patrol units may stay quiet.",
        attentionNote = "WatchGuard Video body-worn or in-car (VISTA / V300 family). IEEE OUI 00:1D:96 is WatchGuard Video, not the WatchGuard firewall company. Patrol units may stay quiet. Pattern match, not identity. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            oui("00:1D:96"),
            name("WatchGuard"),
            name("Watchguard"),
            glob("WatchGuard*"),
            name("VISTA WiFi"),
            name("VISTA XLT"),
        ),
    )

    private fun digitalAlly() = Fleet(
        id = "fleet-digital-ally",
        name = "Digital Ally",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Digital Ally body-worn or in-car camera (FirstVu / EVO). Quiet or LTE-only units will not appear.",
        attentionNote = "Digital Ally body-worn or in-car (FirstVu / EVO family). IEEE OUI 00:23:BD is Digital Ally, Inc. — camera gear, not a chip vendor. Patrol units may stay on LTE and stay quiet. Pattern match, not that officer. Look with your eyes. Not identity.",
        builtIn = true,
        rules = listOf(
            oui("00:23:BD"),
            name("Digital Ally"),
            glob("DigitalAlly*"),
            name("FirstVu"),
            glob("FirstVu*"),
            name("EVO-HD"),
            name("VuLink"),
        ),
    )

    private fun revealMedia() = Fleet(
        id = "fleet-reveal-media",
        name = "Reveal Media",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Reveal Media / BodyWorn camera. Common in UK and some US agencies. Quiet units will not appear.",
        attentionNote = "Reveal Media body-worn camera (D-series / BodyWorn). Name-only when advertised. Patrol units may stay quiet. Pattern match, not that officer. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Reveal Media"),
            glob("Reveal D*"),
            glob("Reveal-D*"),
            name("BodyWorn"),
            glob("BodyWorn*"),
            glob("RS2-*"),
        ),
    )

    private fun wolfcom() = Fleet(
        id = "fleet-wolfcom",
        name = "Wolfcom",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Wolfcom body-worn or in-car camera. Quiet units will not appear.",
        attentionNote = "Wolfcom body-worn or in-car camera. Name-only when advertised. Patrol units may stay quiet. Pattern match, not that officer. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Wolfcom"),
            glob("Wolfcom*"),
            glob("WOLFCOM*"),
        ),
    )

    private fun panasonicIpro() = Fleet(
        id = "fleet-panasonic-ipro",
        name = "Panasonic i-PRO",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Panasonic i-PRO camera or Arbitrator in-car system. Panasonic TVs and phones use other names.",
        attentionNote = "Panasonic i-PRO camera or Arbitrator in-car video. Used on buildings and some patrol cars — video and sometimes plates. Name-only (i-PRO / Arbitrator). Not every Panasonic radio. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("i-PRO"),
            glob("i-PRO*"),
            glob("iPRO*"),
            name("Arbitrator"),
            glob("Arbitrator*"),
        ),
    )

    private fun avigilon() = Fleet(
        id = "fleet-avigilon",
        name = "Avigilon",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Avigilon building or municipal camera, sometimes with LPR.",
        attentionNote = "Motorola Avigilon cameras / LPR. Used on municipal poles and commercial sites — video and sometimes plates. Name-only. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Avigilon"),
            glob("Avigilon*"),
        ),
    )

    private fun axis() = Fleet(
        id = "fleet-axis",
        name = "Axis",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Axis camera, common on municipal poles and public CCTV.",
        attentionNote = "Axis Communications cameras, common on municipal poles and public CCTV. Name-only (AXIS-). Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            glob("AXIS-*"),
            glob("Axis-*"),
            name("AXIS-"),
            name("Axis Camera"),
        ),
    )

    private fun haydenAi() = Fleet(
        id = "fleet-hayden-ai",
        name = "Hayden AI",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Hayden AI bus- or vehicle-mounted camera used for parking and traffic enforcement.",
        attentionNote = "Hayden AI cameras ride on buses and city vehicles — video and plates. Name-only when advertised. LTE-only units will not appear. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Hayden AI"),
            glob("HaydenAI*"),
            glob("Hayden-AI*"),
        ),
    )

    private fun miovision() = Fleet(
        id = "fleet-miovision",
        name = "Miovision",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Miovision intersection / traffic camera (SmartLink / Scout).",
        attentionNote = "Miovision traffic cameras at intersections. Video and sometimes plates. Name-only when advertised. Many units are cellular-only and stay quiet. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Miovision"),
            glob("Miovision*"),
        ),
    )

    private fun tattile() = Fleet(
        id = "fleet-tattile",
        name = "Tattile",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "Tattile ALPR camera, common on European roads and some US sites.",
        attentionNote = "Tattile plate readers on roads and at gates. Name-only when advertised. Pattern match, not that camera. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("Tattile"),
            glob("Tattile*"),
        ),
    )

    private fun liveViewLvt() = Fleet(
        id = "fleet-lvt",
        name = "LVT LiveView",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "LiveView Technologies (LVT) solar surveillance trailer. Most units are cellular-only and will not appear.",
        attentionNote = "LVT / LiveView solar camera trailer — parking lots, construction, some city parks. Video and sometimes plates. Most units use cellular and stay quiet on Wi-Fi/BLE. A LiveView or LVT- name is a pattern, not that trailer. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("LiveView"),
            glob("LiveView*"),
            glob("LVT-*"),
            glob("LVT_*"),
        ),
    )

    private fun unifi() = Fleet(
        id = "fleet-unifi",
        name = "UniFi",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "UniFi / Ubiquiti name on Wi-Fi or BLE, including a U6- or UXG model name. A setup Wi-Fi name that starts with UDM Setup is a Dream Machine. The exact Bluetooth name UDM is a Dream Machine. A Bluetooth name that starts with AP-UBWAPM- is a Wave AP Micro. A Bluetooth name that starts with airFiber 60 LR is an airFiber radio. Prefer UniFi AP for BSSID hits. Instant cameras stay on UniFi Protect.",
        builtIn = true,
        rules = listOf(
            name("UniFi"),
            name("Ubiquiti"),
            glob("UniFi*"),
            glob("UAP-*"),
            glob("U6-*"),
            glob("UXG*"),
            wifiGlob("UDM Setup*"),
            bleGlob("UDM"),
            bleGlob("AP-UBWAPM-*"),
            bleGlob("airFiber 60 LR *"),
        ),
    )

    private fun unifiAp() = Fleet(
        id = "fleet-unifi-ap",
        name = "UniFi AP",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "UniFi / Ubiquiti Wi-Fi access point (including airMAX / AmpliFi). Renamed SSIDs still hit on the board vendor or Ubiquiti vendor tag. Instant cameras stay on UniFi Protect.",
        builtIn = true,
        rules = buildList {
            add(wifiName("UniFi"))
            add(wifiName("Ubiquiti"))
            add(wifiName("UBNT"))
            add(wifiGlob("UniFi*"))
            add(wifiGlob("UAP-*"))
            add(wifiGlob("UBNT*"))
            // IEEE MA-L registered to Ubiquiti Inc (through 2026-06-17). Not the shared IAB 00:50:C2:B0:4.
            listOf(
                "00:15:6D", "00:27:22", "04:18:D6", "0C:EA:14", "18:E8:29", "1C:0B:8B",
                "1C:6A:1B", "24:5A:4C", "24:A4:3C", "28:70:4E", "2C:E5:BD", "44:D9:E7",
                "58:D6:1F", "60:22:32", "68:2E:3C", "68:72:51", "68:D7:9A", "6C:63:F8",
                "70:A7:41", "74:83:C2", "74:AC:B9", "74:F9:2C", "74:FA:29", "78:45:58",
                "78:8A:20", "80:2A:A8", "84:78:48", "8C:30:66", "8C:ED:E1", "90:41:B2",
                "94:2A:6F", "9C:05:D6", "A4:F8:FF", "A8:9C:6C", "AC:8B:A9", "B4:FB:E4",
                "CC:35:D9", "D0:21:F9", "D4:89:C1", "D8:B3:70", "D8:C2:62", "DC:9F:DB",
                "E0:63:DA", "E4:38:83", "F0:9F:C2", "F4:92:BF", "F4:E2:C6", "FC:EC:DA",
            ).forEach { add(wifiOui(it)) }
        },
    )

    private fun hobbyBleSerial() = Fleet(
        id = "fleet-hobby-ble",
        name = "Hobby BLE serial",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "Cheap hobby UART module advertised under a default name (HM-10, JDY, CC41, ESP32 BLE). Common on printers, cars, and DIY. Fieldwatch does not see Classic HC-05/HC-06.",
        attentionNote = "These default BLE serial names are cheap hobby modules. Some pump/ATM overlays have used boards like this so someone nearby can pull data over Bluetooth. The same modules show up on printers, cars, and DIY. If this radio is loud next to a card reader, treat it with caution and look with your eyes. Not proof of a skimmer. A miss is not a clean bill (name changed, Classic HC-05/HC-06, or cellular). Fieldwatch does not connect and does not try default PINs. Fieldwatch does not see Classic HC-05/HC-06.",
        builtIn = true,
        rules = listOf(
            bleName("HMSoft"),
            bleGlob("HMSoft*"),
            bleName("HM-10"),
            bleGlob("HM-10*"),
            bleName("CC41-A"),
            bleGlob("CC41*"),
            bleName("AT-09"),
            bleGlob("AT-09*"),
            bleName("JDY-08"),
            bleName("JDY-10"),
            bleName("JDY-16"),
            bleName("JDY-31"),
            bleGlob("JDY-*"),
            bleName("BT05"),
            bleName("MLT-BT05"),
            bleName("ESP32"),
            bleGlob("ESP32-*"),
        ),
    )

    private fun metaGlasses() = Fleet(
        id = "fleet-meta-glasses",
        name = "Ray-Ban / Meta glasses",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = true,
        notes = "Ray-Ban Meta, Oakley Meta, or Meta Display smart glasses. A Quest or Meta Quest name is the Quest row. The same company IDs also show up on other Meta wearables.",
        attentionNote = "Meta / Luxottica BLE — often Ray-Ban Meta smart glasses. A Bluetooth name that starts with Meta RB Display is these glasses. The same company IDs show up on Quest headsets and other Meta wearables. Not proof someone is recording. A miss is not a clean bill (paired and quiet, asleep, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            mfg(0x01AB),
            mfg(0x058E),
            mfg(0x0D53),
            bleName("Ray-Ban"),
            bleName("RayBan"),
            bleGlob("Ray-Ban*"),
            bleGlob("RayBan*"),
            bleName("Meta View"),
            bleName("Oakley Meta"),
            bleGlob("Meta RB Display*"),
            uuid("FEB7"),
            uuid("FEB8"),
        ),
    )

    private fun metaQuest() = Fleet(
        id = "fleet-meta-quest",
        name = "Meta Quest",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Meta Quest headset. The Bluetooth name is Quest, or it starts with Quest followed by a space or a hyphen, or it starts with Meta Quest. A Meta radio that does not use that name can still match Ray-Ban / Meta glasses.",
        builtIn = true,
        rules = listOf(
            bleGlob("Quest"),
            bleGlob("Quest *"),
            bleGlob("Quest-*"),
            bleGlob("Meta Quest*"),
        ),
    )

    private fun snapSpectacles() = Fleet(
        id = "fleet-snap-spectacles",
        name = "Snap Spectacles",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = true,
        notes = "Snap Spectacles or other Snap BLE product.",
        attentionNote = "Snapchat BLE company ID — used by Snap Spectacles. Other Snap BLE products could match. Not proof of recording. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            mfg(0x03C2),
            bleName("Snap Spectacles"),
            bleName("Spectacles"),
            bleGlob("Spectacles*"),
            uuid("FE45"),
        ),
    )

    private fun vuzix() = Fleet(
        id = "fleet-vuzix",
        name = "Vuzix",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = true,
        notes = "Vuzix smart glasses or other Vuzix BLE wearable.",
        attentionNote = "Vuzix BLE glasses. Not proof of recording. A miss is not a clean bill (paired and quiet, asleep, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            mfg(0x060C),
            bleName("Vuzix"),
            bleGlob("Vuzix*"),
        ),
    )

    private fun brilliantFrame() = Fleet(
        id = "fleet-brilliant-frame",
        name = "Brilliant Labs glasses (Frame / Halo)",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = true,
        notes = "Brilliant Labs Frame or Halo smart glasses. Both have a camera. The BLE service 7A230001…49C4 is in the advert. The name is Frame or Halo plus two hex characters.",
        attentionNote = "Brilliant Labs Frame or Halo glasses. Both have a camera. Not proof someone is recording. A miss is not a clean bill (off, paired and quiet, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            uuid("7A230001-5475-A6A4-654C-8431F6AD49C4"),
        ),
    )

    private fun mentraLive() = Fleet(
        id = "fleet-mentra-live",
        name = "Mentra Live glasses",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = true,
        notes = "Mentra Live camera glasses (12 MP camera, no display). The name starts with Mentra_Live. A name that starts with XyBLE_ is the OEM base these glasses are built on and can be another brand on the same hardware.",
        attentionNote = "Mentra Live camera glasses — they have a camera and microphones. Not proof someone is recording. A miss is not a clean bill (paired and quiet, off, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            bleGlob("Mentra_Live*"),
            bleGlob("XyBLE_*"),
        ),
    )

    private fun evenG1() = Fleet(
        id = "fleet-even-g1",
        name = "Even Realities G1 / G2",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = true,
        notes = "Even Realities G1 or G2 glasses. The Even Realities company id, an Even G1 name, or an Even G2 name (one per arm, L or R). Nordic UART is too common to use as a rule.",
        attentionNote = "Even Realities G1 or G2 glasses. The Even Realities company id or an Even G1 or Even G2 name. Not proof of recording. A miss is not a clean bill (off, renamed, or paired and quiet). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            mfg(0x10F9),
            bleName("Even G1"),
            bleGlob("Even G1*"),
            bleGlob("Even G2_*"),
        ),
    )

    /** TCL company id is phones too. Both rules are required. */
    private fun rayNeo() = Fleet(
        id = "fleet-rayneo",
        name = "RayNeo",
        enabled = true,
        colorIndex = Hue.GLASSES,
        kind = SignatureClass.GLASSES,
        matchAny = false,
        notes = "RayNeo smart glasses. Matches only when the name starts with RayNeo and the advertisement uses the TCL company id. A TCL phone without that name does not match.",
        attentionNote = "RayNeo smart glasses. The name has to start with RayNeo, and the advertisement has to use the TCL company id. A TCL phone without that name does not match. Not proof of recording. A miss is not a clean bill (off, renamed, or paired and quiet). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            mfg(0x0BC6),
            bleGlob("RayNeo*"),
        ),
    )

    private fun hak5Pineapple() = Fleet(
        id = "fleet-hak5-pineapple",
        name = "Hak5 Pineapple",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "Hak5 WiFi Pineapple setup or management AP. Cloned café SSIDs from PineAP look like ordinary Wi-Fi and will not hit this row.",
        attentionNote = "Hak5 WiFi Pineapple setup or management AP (Pineapple_XXXX). That is the admin radio, not every rogue SSID PineAP might impersonate — those look like ordinary café Wi-Fi. A miss is not a clean bill (renamed, or only cloning). Pattern match, not identity. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            glob("Pineapple_*"),
            name("Pineapple_"),
            name("WiFi Pineapple"),
            name("Hak5"),
            glob("Hak5*"),
        ),
    )

    private fun flipperZero() = Fleet(
        id = "fleet-flipper",
        name = "Flipper Zero",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "Flipper Zero (or other Flipper Devices). Default name starts with Flipper. Official firmware keeps its service UUID when the name changes. Custom firmware can hide it.",
        attentionNote = "Flipper Zero (or other Flipper Devices) BLE. Default name starts with Flipper. Official firmware also advertises service 3080, 3081, 3082, or 3083, so a renamed official unit still matches. Newer units may use IEEE OUI 0C:FA:22. Custom firmware can change the name, the service, and the MAC. Not proof of an attack. A miss is not a clean bill (Bluetooth off, or custom firmware). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            oui("0C:FA:22"),
            uuid("3080"),
            uuid("3081"),
            uuid("3082"),
            uuid("3083"),
            bleName("Flipper"),
            bleGlob("Flipper*"),
            bleName("Flipper Zero"),
        ),
    )

    private fun pwnagotchi() = Fleet(
        id = "fleet-pwnagotchi",
        name = "Pwnagotchi",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "Pwnagotchi-style Wi-Fi handshake collector. Classic units use a distinctive BSSID and the name pwnagotchi.",
        attentionNote = "Pwnagotchi-style Wi-Fi handshake collector. Classic units beacon BSSID de:ad:be:ef:de:ad. A pwnagotchi name is a pattern. Not proof of an attack. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            MatchRule(RuleKind.MAC_PREFIX, text = "DE:AD:BE:EF:DE:AD"),
            name("pwnagotchi"),
            glob("pwnagotchi*"),
        ),
    )

    private fun marauderDeauther() = Fleet(
        id = "fleet-marauder",
        name = "Marauder / Deauther",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "ESP32 Marauder or Spacehuhn-style Wi-Fi deauther on a default name. Same boards are DIY; renamed units miss.",
        attentionNote = "ESP32 Marauder or Spacehuhn-style Wi-Fi deauther default names. Same boards are DIY. Not proof of an attack. A miss is not a clean bill (renamed). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            name("MarauderAP"),
            name("Marauder"),
            glob("Marauder*"),
            name("ESP32 Marauder"),
            name("Deauther"),
            glob("Deauther*"),
        ),
    )

    private fun ghostEsp() = Fleet(
        id = "fleet-ghostesp",
        name = "GhostESP",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "GhostESP ESP32 audit firmware. Default setup AP is GhostNet. Same boards are DIY; renamed units miss.",
        attentionNote = "GhostESP ESP32 audit firmware default AP (GhostNet). Same boards are DIY. Not proof of an attack. A miss is not a clean bill (renamed). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            wifiName("GhostNet"),
            wifiGlob("GhostNet*"),
        ),
    )

    private fun bruceFirmware() = Fleet(
        id = "fleet-bruce",
        name = "Bruce",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "Bruce ESP32 pentest firmware. Default setup AP is BruceNet. Same boards are DIY; renamed units and evil-portal SSIDs miss.",
        attentionNote = "Bruce ESP32 pentest firmware default AP (BruceNet). Same boards are DIY. Evil-portal SSIDs look like ordinary Wi-Fi and will not hit this row. Not proof of an attack. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            wifiName("BruceNet"),
            wifiGlob("BruceNet*"),
        ),
    )

    private fun porkchop() = Fleet(
        id = "fleet-porkchop",
        name = "Porkchop",
        enabled = true,
        colorIndex = Hue.HACKING,
        kind = SignatureClass.HACKING,
        matchAny = true,
        notes = "Porkchop pentest firmware on a Cardputer or Cheap Yellow Display. Default AP name PORKCHOP. BLE spam that spoofs Apple/Android is not this row.",
        attentionNote = "M5PORKCHOP / Porkchop — pocket Wi-Fi pentest firmware (Cardputer or Cheap Yellow Display). Default CYD remote AP is named PORKCHOP. BACON-mode fake APs brand vendor IE 50:52:4B. A miss is not a clean bill (renamed, passive only, or no AP). Pattern match, not identity, not proof of an attack. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            glob("PORKCHOP"),
            glob("M5PORKCHOP*"),
            vendorIe("50:52:4B"),
        ),
    )

    private fun pokemonGoPlus() = Fleet(
        id = "fleet-pokemon-go-plus",
        name = "Pokemon GO Plus",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Nintendo Pokémon GO Plus or Plus + wrist accessory. Not a Joy-Con or Switch.",
        builtIn = true,
        rules = listOf(
            uuid("138C35B6-0000-1000-8000-00805F9B34FB"),
            uuid("21c50462-67cb-63a3-5c4c-82b5b9939aeb"),
            bleName("Pokemon GO Plus"),
            bleGlob("Pokemon GO Plus*"),
        ),
    )

    private fun hatch() = Fleet(
        id = "fleet-hatch",
        name = "Hatch",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Hatch Rest / Restore / Mini sound machine. Nursery / bedroom noise.",
        builtIn = true,
        rules = listOf(
            mfg(0x0434),
            bleName("Hatch Rest"),
            bleGlob("Hatch Rest*"),
            bleGlob("Hatch Restore*"),
            bleGlob("Hatch Mini*"),
        ),
    )

    private fun bhyve() = Fleet(
        id = "fleet-bhyve",
        name = "Orbit B-hyve",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Orbit B-hyve hose timer / irrigation.",
        builtIn = true,
        rules = listOf(
            oui("44:67:55"),
            uuid("FE32"),
            bleName("bhyve"),
            bleGlob("bhyve*"),
            bleGlob("B-hyve*"),
        ),
    )

    private fun samsungAppliance() = Fleet(
        id = "fleet-samsung-appliance",
        name = "Samsung appliance",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Samsung Family Hub fridge, range, oven, washer, or dryer. Wi-Fi setup, or a Bluetooth name that starts with [oven], Samsung Range, Bespoke Refrig, or Bespoke Family. Not a SmartTag.",
        builtIn = true,
        rules = listOf(
            wifiGlob("[fridge]*"),
            wifiGlob("[oven]*"),
            wifiGlob("[range]*"),
            wifiGlob("[cooktop]*"),
            wifiGlob("[refrigerator]*"),
            wifiGlob("[washer]*"),
            wifiGlob("[dryer]*"),
            bleGlob("[oven]*"),
            bleGlob("Samsung Range*"),
            bleGlob("Bespoke Refrig*"),
            bleGlob("Bespoke Family*"),
        ),
    )

    private fun ecoWater() = Fleet(
        id = "fleet-ecowater",
        name = "EcoWater",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "EcoWater / water-softener setup Wi-Fi. Home plumbing IoT.",
        builtIn = true,
        rules = listOf(
            wifiGlob("H2O-????????????"),
        ),
    )

    private fun fieldy() = Fleet(
        id = "fleet-fieldy",
        name = "Fieldy",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Fieldy pendant — wearable AI note-taker.",
        attentionNote = "Fieldy wearable AI note-taker (pendant). It records conversations and transcribes them. Not proof someone is recording you. A miss is not a clean bill (off, paired and quiet, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            bleName("Fieldy"),
            bleGlob("Fieldy*"),
        ),
    )

    private fun plaud() = Fleet(
        id = "fleet-plaud",
        name = "Plaud Note",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Plaud Note / NotePin AI meeting recorder.",
        attentionNote = "Plaud Note / NotePin AI recorder. It records meetings. Not proof someone is recording you. A miss is not a clean bill (off, renamed, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            bleName("Plaud Note"),
            bleGlob("Plaud Note*"),
            bleGlob("Plaud NotePin*"),
        ),
    )

    private fun limitlessPendant() = Fleet(
        id = "fleet-limitless",
        name = "Limitless Pendant",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Limitless / Rewind AI pendant — wearable conversation recorder.",
        attentionNote = "Limitless Pendant wearable recorder. BLE service 632de001. It records conversations. Not proof someone is recording you. A miss is not a clean bill (off, paired and quiet, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            uuid("632DE001-604C-446B-A80F-7963E950F3FB"),
            bleName("Limitless"),
            bleGlob("Limitless*"),
        ),
    )

    private fun beePendant() = Fleet(
        id = "fleet-bee",
        name = "Bee Pendant",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Bee Pioneer wearable recorder (now Amazon). A Bee that advertises service d5c4 matches. The name Bee Pioneer still matches, and the long service still matches. Always-on audio capture.",
        attentionNote = "Bee Pioneer wearable recorder (Amazon). The short service d5c4 is what a Pioneer advertisement carries. It records conversations. Not proof someone is recording you. A miss is not a clean bill (off, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            uuid("03D5D5C4-A86C-11EE-9D89-8F2089A49E7E"),
            bleName("Bee Pioneer"),
            bleGlob("Bee Pioneer*"),
            uuid("D5C4"),
        ),
    )

    private fun pocket() = Fleet(
        id = "fleet-pocket",
        name = "Pocket",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Pocket AI note-taker. A Bluetooth name that starts with PKT01_ is this recorder. That name is sent while pairing and while no phone is connected. The Wi-Fi name is hidden. The color in the name is not part of the rule.",
        attentionNote = "Pocket AI note-taker. Bluetooth name PKT01_. It records conversations. Not proof someone is recording you. A miss is not a clean bill (off, connected to its phone, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            bleGlob("PKT01_*"),
        ),
    )

    private fun omiPendant() = Fleet(
        id = "fleet-omi",
        name = "Omi",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Omi / OpenGlass wearable recorder or camera glasses. Arduino-default 19B10000 is too common to use as a rule.",
        attentionNote = "Omi pendant or OpenGlass camera glasses. Name or BLE service 23ba7924. It can record audio (OpenGlass also has a camera). Not proof someone is recording you. A miss is not a clean bill (off, renamed, or a DIY board using other names). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            uuid("23BA7924-0000-1000-7450-346EAC492E92"),
            bleGlob("Omi"),
            bleGlob("Omi-*"),
            bleName("OpenGlass"),
            bleGlob("OpenGlass*"),
        ),
    )

    private fun friendPendant() = Fleet(
        id = "fleet-friend-pendant",
        name = "Friend Pendant",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Friend AI necklace — wearable companion that listens.",
        attentionNote = "Friend Pendant / necklace. BLE service 1a3fd0e7. It listens to conversations. Not proof someone is recording you. A miss is not a clean bill (off, or a different brand). Look with your eyes.",
        builtIn = true,
        rules = listOf(
            uuid("1A3FD0E7-B1F3-AC9E-2E49-B647B2C4F8DA"),
            bleName("Friend Pendant"),
            bleGlob("Friend Pendant*"),
        ),
    )

    private fun retailLedSign() = Fleet(
        id = "fleet-retail-led-sign",
        name = "Retail LED sign",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.SIGNAGE,
        matchAny = true,
        notes = "BLE LED message display. The advertised name is the sign text, not a product name.",
        builtIn = true,
        rules = listOf(
            uuid("56D63956-93E7-11EE-B9D1-0242AC120002"),
        ),
    )

    private fun electronicShelfLabel() = Fleet(
        id = "fleet-esl",
        name = "Electronic shelf label",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.SIGNAGE,
        matchAny = true,
        notes = "Electronic shelf label (store price tag) on the Bluetooth ESL service. Most Hanshow / SES-imagotag tags use a private radio and will not hit this.",
        builtIn = true,
        rules = listOf(
            uuid("1857"),
        ),
    )

    private fun unifiProtect() = Fleet(
        id = "fleet-unifi-protect",
        name = "UniFi Protect",
        enabled = true,
        colorIndex = Hue.SURVEILLANCE,
        kind = SignatureClass.SURVEILLANCE,
        matchAny = true,
        notes = "UniFi Protect Instant camera in BLE setup. Not a UniFi Wi-Fi access point.",
        builtIn = true,
        rules = listOf(
            bleGlob("UVC G* Instant"),
            bleName("UVC G3 Instant"),
            bleName("UVC G4 Instant"),
            bleName("UVC G6 Instant"),
        ),
    )

    private fun teslaTstpms() = Fleet(
        id = "fleet-tesla-tstpms",
        name = "Tesla tsTPMS",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Tesla BLE tire sensor. Decoded fields can show pressure, temperature, and battery when the sensor is awake. Pattern match, not that car. Phone-as-key stays on the Tesla row.",
        builtIn = true,
        decode = CatalogDecodes.teslaTstpms,
        rules = listOf(
            bleName("tsTPMS"),
            bleGlob("tsTPMS*"),
        ),
    )

    private fun radiacode() = Fleet(
        id = "fleet-radiacode",
        name = "RadiaCode",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "RadiaCode handheld radiation detector.",
        builtIn = true,
        rules = listOf(
            uuid("E63215E5-7003-49D8-96B0-B024798FB901"),
            bleName("RadiaCode"),
            bleGlob("RadiaCode*"),
        ),
    )

    private fun lgWebosTv() = Fleet(
        id = "fleet-lg-webos",
        name = "LG webOS TV",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "LG webOS TV. Unnamed LG radios can also hit this row.",
        builtIn = true,
        rules = listOf(
            uuid("FEB9"),
            bleName("webOS TV"),
            bleGlob("[LG] webOS*"),
            bleGlob("webOS TV*"),
        ),
    )

    private fun roku() = Fleet(
        id = "fleet-roku",
        name = "Roku",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Roku streaming stick or Roku TV. Often a hidden Wi-Fi Direct AP for the remote. Not an ISP router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("DIRECT-roku*"),
                wifiGlob("DIRECT-Roku*"),
                wifiGlob("Roku-*"),
            ),
            ApVendorOuis.ROKU,
        ),
    )

    private fun nespresso() = Fleet(
        id = "fleet-nespresso",
        name = "Nespresso",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Nespresso machine (Vertuo / Barista).",
        builtIn = true,
        rules = listOf(
            mfg(0x0225),
            uuid("06AA1910-F22A-11E3-9DAA-0002A5D5C51B"),
            uuid("65241910-0253-11E7-93AE-92361F002671"),
            uuid("96600100-526E-4676-A11A-AF1EB848165B"),
            bleName("Vertuo"),
            bleGlob("Vertuo*"),
            bleGlob("Venus_*"),
        ),
    )

    private fun epson() = Fleet(
        id = "fleet-epson",
        name = "Epson",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Epson EcoTank, Expression, or WorkForce printer (Wi-Fi Direct or BLE). A Wi-Fi Direct name can contain EPSON-EP-. An Expression Bluetooth name starts with XP- and ends with Series. An EcoTank Bluetooth name can be L3250 Series or L6270 Series.",
        builtIn = true,
        rules = listOf(
            wifiGlob("*EPSON-ET-*"),
            wifiGlob("*EPSON-WF-*"),
            wifiGlob("*EPSON-EP-*"),
            bleGlob("EPSON-ET-*"),
            bleGlob("EPSON-WF-*"),
            bleName("EPSON-ET"),
            bleName("EPSON-WF"),
            bleGlob("ET-* Series"),
            wifiGlob("ET-* Series"),
            bleGlob("XP-* Series"),
            bleGlob("L3250 Series"),
            bleGlob("L6270 Series"),
        ),
    )

    private fun shokz() = Fleet(
        id = "fleet-shokz",
        name = "Shokz",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Shokz bone-conduction headphones (OpenRun / OpenFit). Worn on the head, not a tracker.",
        builtIn = true,
        rules = listOf(
            bleName("Shokz"),
            bleName("OpenRun"),
            bleName("OpenFit"),
            bleGlob("LE-OpenRun*"),
            bleGlob("OpenRun*"),
            bleGlob("OpenFit*"),
        ),
    )

    private fun remoteId() = Fleet(
        id = "fleet-remote-id",
        name = "Remote ID",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "In-flight drone digital license plate (ASTM / FAA Remote ID). Decoded fields can show ID, position, heading, and operator location (takeoff, live GPS, or a fixed point). EU class shows only when the plate says EU. The French Direct Remote ID plate can fill aircraft position, altitude, speed, course, and the takeoff pin. Height above takeoff is not the aircraft pin. Pattern match, not a tail number. Wi-Fi Remote ID often misses on stock Android.",
        builtIn = true,
        decode = CatalogDecodes.remoteId,
        rules = listOf(
            uuid("FFFA"),
            vendorIe("FA:0B:BC"),
            vendorIe("6A:5C:35"),
        ),
    )

    private fun skydio() = Fleet(
        id = "fleet-skydio",
        name = "Skydio",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Skydio drone (common in US public-safety / enterprise). In-flight Remote ID is often Wi-Fi and easy to miss — the Remote ID row is the license plate.",
        builtIn = true,
        rules = listOf(
            name("Skydio"),
            glob("Skydio*"),
            bleGlob("Skydio*"),
            wifiGlob("Skydio*"),
        ),
    )

    private fun autel() = Fleet(
        id = "fleet-autel",
        name = "Autel",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Autel drone, controller, or setup Wi-Fi. In-flight digital license plate is the Remote ID row.",
        builtIn = true,
        rules = listOf(
            name("Autel"),
            glob("Autel*"),
            wifiGlob("Autel_*"),
            bleGlob("Autel*"),
        ),
    )

    private fun parrot() = Fleet(
        id = "fleet-parrot",
        name = "Parrot",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Parrot ANAFI, Bebop, or Skycontroller. In-flight digital license plate is the Remote ID row. Not a Parrot car kit.",
        builtIn = true,
        rules = listOf(
            name("ANAFI"),
            glob("ANAFI*"),
            name("Bebop"),
            glob("Bebop*"),
            name("Skycontroller"),
            glob("Skycontroller*"),
            bleGlob("ANAFI*"),
            wifiGlob("ANAFI*"),
            bleGlob("Bebop*"),
            wifiGlob("Bebop*"),
            bleGlob("Skycontroller*"),
            wifiGlob("Skycontroller*"),
        ),
    )

    private fun hoverAir() = Fleet(
        id = "fleet-hoverair",
        name = "HOVERAir",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "HOVERAir pocket selfie drone. In-flight digital license plate (PRO / PROMAX) is the Remote ID row.",
        builtIn = true,
        rules = listOf(
            name("HOVERAir"),
            glob("HOVERAir*"),
            wifiGlob("Hover*"),
            wifiGlob("HoverX1*"),
            bleGlob("Hover*"),
            bleGlob("HOVERAir*"),
        ),
    )

    private fun tello() = Fleet(
        id = "fleet-tello",
        name = "Tello",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Ryze Tello or Tello Talent. The name starts with TELLO or RMTT. A renamed network misses. Often no Remote ID plate.",
        builtIn = true,
        rules = listOf(
            glob("TELLO*"),
            glob("RMTT*"),
        ),
    )

    private fun potensic() = Fleet(
        id = "fleet-potensic",
        name = "Potensic",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Potensic drone, including ATOM. The name starts with Potensic. A bare ATOM name does not match. A renamed network misses. Often no Remote ID plate.",
        builtIn = true,
        rules = listOf(glob("Potensic*")),
    )

    private fun holyStone() = Fleet(
        id = "fleet-holystone",
        name = "Holy Stone",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Holy Stone drone. The name starts with HolyStone or Holy Stone. A generic camera name does not match. A renamed network misses.",
        builtIn = true,
        rules = listOf(
            glob("HolyStone*"),
            glob("Holy Stone*"),
        ),
    )

    private fun hubsan() = Fleet(
        id = "fleet-hubsan",
        name = "Hubsan",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Hubsan drone. The name starts with Hubsan. A renamed network misses. Often no Remote ID plate.",
        builtIn = true,
        rules = listOf(glob("Hubsan*")),
    )

    private fun yuneec() = Fleet(
        id = "fleet-yuneec",
        name = "Yuneec",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Yuneec drone. The name starts with Yuneec. A renamed network misses. Often no Remote ID plate.",
        builtIn = true,
        rules = listOf(glob("Yuneec*")),
    )

    private fun swellPro() = Fleet(
        id = "fleet-swellpro",
        name = "SwellPro",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "SwellPro waterproof drone. The name starts with SwellPro. A renamed network misses. Often no Remote ID plate.",
        builtIn = true,
        rules = listOf(glob("SwellPro*")),
    )

    private fun crazyflie() = Fleet(
        id = "fleet-crazyflie",
        name = "Crazyflie",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Bitcraze Crazyflie lab drone. The name starts with Crazyflie. The Bitcraze company id is not a rule.",
        builtIn = true,
        rules = listOf(glob("Crazyflie*")),
    )

    private fun expressLrs() = Fleet(
        id = "fleet-elrs",
        name = "ExpressLRS",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "The name is the setup network. It can be the transmitter, the receiver, or a backpack. The link used in flight does not advertise this.",
        builtIn = true,
        rules = listOf(wifiGlob("ExpressLRS*")),
    )

    private fun tbsCrossfire() = Fleet(
        id = "fleet-tbs-crossfire",
        name = "TBS Crossfire",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "TBS Crossfire radio transmitter or FUSION video receiver Wi-Fi. It's on the pilot's side, not the aircraft. The pilot can turn the network off or hide it.",
        builtIn = true,
        rules = listOf(wifiGlob("TBS_XF_AP_*")),
    )

    private fun cradlepoint() = Fleet(
        id = "fleet-cradlepoint",
        name = "Cradlepoint",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Cradlepoint vehicle router (IBR / R-series). Common in police, EMS, utilities, and commercial fleets. Hidden SSIDs still hit on the board vendor.",
        attentionNote = "Ericsson Cradlepoint vehicle router (IBR / R-series). Common in US police and public-safety fleets; also utilities, EMS, and commercial fleet. Hidden or renamed SSIDs still hit on the CradlePoint IEEE OUI. Pattern match, not that agency or that car. Look with your eyes.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiName("Cradlepoint"),
                wifiGlob("Cradlepoint*"),
                wifiGlob("IBR*"),
                wifiGlob("IBR900*"),
                wifiGlob("IBR1100*"),
                wifiGlob("IBR1700*"),
                wifiGlob("IBR600*"),
                wifiGlob("IBR600C*"),
                wifiGlob("IBR650*"),
                wifiGlob("IBR950*"),
                wifiGlob("IBR200*"),
                wifiGlob("R1900*"),
                wifiGlob("R2100*"),
                wifiGlob("R2105*"),
                wifiGlob("R920*"),
            ),
            ApVendorOuis.CRADLEPOINT,
        ),
    )

    private fun airlink() = Fleet(
        id = "fleet-airlink",
        name = "AirLink",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Sierra Wireless AirLink vehicle / fleet gateway. Common in public-safety and commercial fleets. Hidden SSIDs still hit on the board vendor.",
        attentionNote = "Sierra Wireless AirLink vehicle gateway. Common in US police and public-safety fleets; also commercial fleet. Hidden or renamed SSIDs still hit on the Sierra Wireless IEEE OUI. Pattern match, not that agency or that car. Look with your eyes.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiName("AirLink"),
                wifiGlob("AirLink*"),
                wifiGlob("AIRLINK*"),
            ),
            ApVendorOuis.AIRLINK,
        ),
    )

    private fun compex() = Fleet(
        id = "fleet-compex",
        name = "Compex",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Compex vehicle or agency Wi-Fi access point. Same boards appear on other Compex radios.",
        attentionNote = "Compex Wi-Fi AP. Some US public-safety agencies use these in vehicles. The same IEEE OUIs appear on other Compex radios. Pattern match, not that agency. Look with your eyes.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("114K-*"),
            ),
            ApVendorOuis.COMPEX,
        ),
    )

    private fun utilityInc() = Fleet(
        id = "fleet-utility-inc",
        name = "Utility Inc",
        enabled = true,
        colorIndex = Hue.LAW,
        kind = SignatureClass.LAW_ENFORCEMENT,
        matchAny = true,
        notes = "Utility, Inc vehicle or public-safety access point.",
        attentionNote = "Utility, Inc radio. Reported in public-safety vehicle AP work. Pattern match, not that agency. Look with your eyes.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.UTILITY_INC),
    )

    private fun cisco() = Fleet(
        id = "fleet-cisco",
        name = "Cisco",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Cisco Aironet / Catalyst / Business access point. Fieldwatch sees AP beacons, not phones or switches. Meraki has its own row.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Cisco*"),
                wifiGlob("tsunami"),
            ),
            ApVendorOuis.CISCO + ApVendorOuis.CISCO_SPVTG,
        ),
    )

    private fun aruba() = Fleet(
        id = "fleet-aruba",
        name = "Aruba",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "HPE Aruba campus or Instant On Wi-Fi access point. An HPE BSSID here is an AP, not a server. Not an HP printer.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Aruba*"),
                wifiGlob("SetMeUp*"),
                wifiGlob("InstantOn*"),
            ),
            ApVendorOuis.HPE,
        ),
    )

    private fun ruckus() = Fleet(
        id = "fleet-ruckus",
        name = "Ruckus",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "RUCKUS Unleashed / ZoneFlex campus access point. Not the Arris cable-modem family.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Ruckus*"),
                wifiGlob("Configure.Me*"),
                wifiGlob("Config.Me*"),
            ),
            ApVendorOuis.RUCKUS,
        ),
    )

    private fun ruijie() = Fleet(
        id = "fleet-ruijie",
        name = "Ruijie",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Ruijie / Reyee campus or SMB access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("@Reyee*"),
                wifiGlob("Reyee*"),
                wifiGlob("Ruijie*"),
            ),
            ApVendorOuis.RUIJIE,
        ),
    )

    private fun fortinet() = Fleet(
        id = "fleet-fortinet",
        name = "Fortinet",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Fortinet FortiAP / FortiWiFi campus or branch access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Fortinet*"),
                wifiGlob("FortiAP*"),
                wifiGlob("FAP-config*"),
            ),
            ApVendorOuis.FORTINET,
        ),
    )

    private fun mikrotik() = Fleet(
        id = "fleet-mikrotik",
        name = "MikroTik",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "MikroTik RouterOS access point or travel router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("MikroTik*"),
            ),
            ApVendorOuis.MIKROTIK,
        ),
    )

    private fun engenius() = Fleet(
        id = "fleet-engenius",
        name = "EnGenius",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "EnGenius Cloud / ECW access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("EnGenius*"),
                wifiGlob("EnMGMT*"),
            ),
            ApVendorOuis.ENGENIUS,
        ),
    )

    private fun zyxel() = Fleet(
        id = "fleet-zyxel",
        name = "Zyxel",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Zyxel home or SMB gateway / access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Zyxel*"),
            ),
            ApVendorOuis.ZYXEL,
        ),
    )

    private fun peplink() = Fleet(
        id = "fleet-peplink",
        name = "Peplink",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Peplink / Pepwave travel or branch router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Peplink*"),
                wifiGlob("Pepwave*"),
            ),
            ApVendorOuis.PEPLINK,
        ),
    )

    private fun openwrt() = Fleet(
        id = "fleet-openwrt",
        name = "OpenWrt",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "OpenWrt factory SSID on a flashed travel / DIY router that was never renamed.",
        builtIn = true,
        rules = listOf(
            wifiGlob("OpenWrt*"),
        ),
    )

    private fun arris() = Fleet(
        id = "fleet-arris",
        name = "Arris",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Arris / SURFboard cable gateway. After the ISP renames the Wi-Fi, the board vendor still hits.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Arris*"),
                wifiGlob("SURFboard*"),
            ),
            ApVendorOuis.ARRIS + ApVendorOuis.COMMSCOPE,
        ),
    )

    private fun mist() = Fleet(
        id = "fleet-mist",
        name = "Mist",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Juniper Mist campus access point. Cloud SSIDs are site names; the board vendor is the hit.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.MIST),
    )

    private fun tMobile() = Fleet(
        id = "fleet-tmobile",
        name = "T-Mobile",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "T-Mobile Home Internet or hotspot. Gateways are often HUMAX / Arcadyan / Askey OEM.",
        builtIn = true,
        rules = listOf(
            wifiGlob("TMOBILE*"),
            wifiGlob("T-Mobile*"),
        ),
    )

    private fun humax() = Fleet(
        id = "fleet-humax",
        name = "HUMAX",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "HUMAX 5G or cable gateway. Often T-Mobile Home Internet in the field.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.HUMAX),
    )

    private fun sagemcom() = Fleet(
        id = "fleet-sagemcom",
        name = "Sagemcom",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Sagemcom ISP gateway. Common Comcast / other cable OEM.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.SAGEMCOM),
    )

    private fun arcadyan() = Fleet(
        id = "fleet-arcadyan",
        name = "Arcadyan",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Arcadyan ISP gateway or mesh. Common Verizon / T-Mobile OEM.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.ARCADYAN),
    )

    private fun askey() = Fleet(
        id = "fleet-askey",
        name = "Askey",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Askey 5G / ISP gateway. Common T-Mobile Home Internet OEM.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.ASKEY),
    )

    private fun calix() = Fleet(
        id = "fleet-calix",
        name = "Calix",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Calix fiber gateway (GigaSpire class). A Wi-Fi name that is CXNK plus eight characters is a GigaSpire. After rename, the board vendor still hits.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(wifiGlob("CXNK????????*")),
            ApVendorOuis.CALIX,
        ),
    )

    private fun nokiaNsn() = Fleet(
        id = "fleet-nokia",
        name = "Nokia",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Nokia ISP gateway or small cell. Not a Nokia phone.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.NOKIA_NSN),
    )

    private fun airties() = Fleet(
        id = "fleet-airties",
        name = "AirTies",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "AirTies ISP mesh extender. Carrier-issued home mesh.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.AIRTIES),
    )

    private fun tenda() = Fleet(
        id = "fleet-tenda",
        name = "Tenda",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Tenda consumer router or extender.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Tenda*"),
                wifiName("Tenda"),
            ),
            ApVendorOuis.TENDA,
        ),
    )

    private fun wavlink() = Fleet(
        id = "fleet-wavlink",
        name = "WAVLINK",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "WAVLINK consumer travel / home router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("WAVLINK*"),
                wifiGlob("Wavlink*"),
            ),
            ApVendorOuis.WINSTARS,
        ),
    )

    private fun sercomm() = Fleet(
        id = "fleet-sercomm",
        name = "Sercomm",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Sercomm ISP gateway. Common cable / fiber OEM.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.SERCOMM),
    )

    private fun luxul() = Fleet(
        id = "fleet-luxul",
        name = "Luxul",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Luxul / Legrand small-business access point.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.LUXUL),
    )

    private fun sophos() = Fleet(
        id = "fleet-sophos",
        name = "Sophos",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Sophos firewall or access point. Campus / SMB Wi-Fi, not a camera pole.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.SOPHOS),
    )

    private fun aumovio() = Fleet(
        id = "fleet-aumovio",
        name = "AUMOVIO",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Vehicle Wi-Fi from an AUMOVIO (ex-Continental) module. The car’s AP, not an ISP router.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.AUMOVIO),
    )

    private fun centuryLink() = Fleet(
        id = "fleet-centurylink",
        name = "CenturyLink",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "CenturyLink factory gateway name. Renamed fiber Wi-Fi misses this row.",
        builtIn = true,
        rules = listOf(
            wifiGlob("CenturyLink*"),
        ),
    )

    private fun gmHotspot() = Fleet(
        id = "fleet-gm-hotspot",
        name = "GM hotspot",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "GM in-car hotspot (Cadillac, GMC, Buick). A GMC name with four characters is the car. myChevrolet has its own row. BSSID is often randomized.",
        builtIn = true,
        rules = listOf(
            mfg(0x0068),
            wifiGlob("myCadillac*"),
            wifiGlob("myGMC*"),
            wifiGlob("myBuick*"),
            wifiGlob("CADILLAC*"),
            wifiGlob("BUICK*"),
            wifiGlob("CHEVROLET*"),
            wifiGlob("GMC????"),
        ),
    )

    private fun audiMmi() = Fleet(
        id = "fleet-audi-mmi",
        name = "Audi MMI",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Audi in-car MMI hotspot. Factory name from the car, not a dealer.",
        builtIn = true,
        rules = listOf(
            mfg(0x010E),
            bleName("Audi"),
            wifiGlob("Audi_MMI_*"),
            wifiGlob("Audi MMI*"),
        ),
    )

    private fun extremeNetworks() = Fleet(
        id = "fleet-extreme",
        name = "Extreme",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Extreme Networks campus access point. Cloud SSIDs are site names; the board vendor is the hit.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.EXTREME),
    )

    private fun adtran() = Fleet(
        id = "fleet-adtran",
        name = "Adtran",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Adtran fiber gateway. Common CenturyLink / Lumen / Quantum Fiber OEM.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Adtran*"),
            ),
            ApVendorOuis.ADTRAN,
        ),
    )

    private fun cambium() = Fleet(
        id = "fleet-cambium",
        name = "Cambium",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Cambium or IgniteNet outdoor / WISP access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Cambium*"),
                wifiGlob("cnPilot*"),
                wifiGlob("IgniteNet*"),
            ),
            ApVendorOuis.CAMBIUM,
        ),
    )

    private fun trendnet() = Fleet(
        id = "fleet-trendnet",
        name = "TRENDnet",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "TRENDnet consumer access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("TRENDnet*"),
            ),
            ApVendorOuis.TRENDNET,
        ),
    )

    private fun cudy() = Fleet(
        id = "fleet-cudy",
        name = "Cudy",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Cudy travel or home router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Cudy*"),
            ),
            ApVendorOuis.CUDY,
        ),
    )

    private fun snapAv() = Fleet(
        id = "fleet-snapav",
        name = "SnapAV",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Control4 / Wattbox home-AV processor or power unit.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Control4*"),
                wifiGlob("Wattbox*"),
                wifiGlob("WattBox*"),
            ),
            ApVendorOuis.SNAPAV,
        ),
    )

    private fun vantiva() = Fleet(
        id = "fleet-vantiva",
        name = "Vantiva",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Vantiva (ex-Technicolor) ISP gateway. After the ISP renames the Wi-Fi, the board vendor still hits.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Technicolor*"),
                wifiGlob("THOMSON*"),
                wifiGlob("Vantiva*"),
            ),
            ApVendorOuis.VANTIVA,
        ),
    )

    private fun hitron() = Fleet(
        id = "fleet-hitron",
        name = "Hitron",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Hitron cable gateway. Common Xfinity OEM; the Xfinity name row can also hit.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Hitron*"),
            ),
            ApVendorOuis.HITRON,
        ),
    )

    private fun actiontec() = Fleet(
        id = "fleet-actiontec",
        name = "Actiontec",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Actiontec FiOS / Frontier gateway. Often a Verizon box; the Verizon name row can also hit.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Actiontec*"),
            ),
            ApVendorOuis.ACTIONTEC,
        ),
    )

    private fun buffalo() = Fleet(
        id = "fleet-buffalo",
        name = "Buffalo",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Buffalo AirStation home router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Buffalo*"),
                wifiGlob("AirStation*"),
            ),
            ApVendorOuis.BUFFALO,
        ),
    )

    private fun grandstream() = Fleet(
        id = "fleet-grandstream",
        name = "Grandstream",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Grandstream GWN office access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Grandstream*"),
                wifiGlob("GWN*"),
            ),
            ApVendorOuis.GRANDSTREAM,
        ),
    )

    private fun edgecore() = Fleet(
        id = "fleet-edgecore",
        name = "Edgecore",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Edgecore campus / open Wi-Fi access point. Cloud SSIDs are site names; the board vendor is the hit.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.EDGECORE),
    )

    private fun watchGuard() = Fleet(
        id = "fleet-watchguard-ap",
        name = "WatchGuard AP",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "WatchGuard firewall or access point. Not WatchGuard Video body-worn cameras.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.WATCHGUARD),
    )

    private fun mojo() = Fleet(
        id = "fleet-mojo",
        name = "Mojo",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Mojo / Arista Cognitive Wi-Fi campus access point.",
        builtIn = true,
        rules = withWifiOuis(emptyList(), ApVendorOuis.MOJO),
    )

    private fun winegard() = Fleet(
        id = "fleet-winegard",
        name = "Winegard",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Winegard RV or marine Wi-Fi antenna / router.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Winegard*"),
            ),
            ApVendorOuis.WINEGARD,
        ),
    )

    private fun inseego() = Fleet(
        id = "fleet-inseego",
        name = "Inseego",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Inseego 5G / MiFi hotspot. The Wi-Fi name can start with Inseego, or with DO_NOT_CONNECT_MESH-FX4100-.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Inseego*"),
                wifiGlob("DO_NOT_CONNECT_MESH-FX4100-*"),
            ),
            ApVendorOuis.INSEEGO,
        ),
    )

    private fun franklin() = Fleet(
        id = "fleet-franklin",
        name = "Franklin",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Franklin 5G / LTE home-internet gateway (often carrier-issued). Guest SSIDs still hit. A Wi-Fi name that starts with Franklin T10 is a Franklin hotspot.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("RG3100*"),
                wifiGlob("Franklin T10*"),
            ),
            ApVendorOuis.FRANKLIN,
        ),
    )

    private fun synology() = Fleet(
        id = "fleet-synology",
        name = "Synology",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Synology NAS or router access point.",
        builtIn = true,
        rules = withWifiOuis(
            listOf(
                wifiGlob("Synology*"),
            ),
            ApVendorOuis.SYNOLOGY,
        ),
    )

    private fun honeywellXenonHc() = Fleet(
        id = "fleet-honeywell-xenon-hc",
        name = "Honeywell Xenon HC",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Honeywell Xenon healthcare barcode scanner or its charge base (white, disinfectant-ready). Clinic / hospital kit, not a home thermostat and not a warehouse-only Xenon.",
        builtIn = true,
        rules = listOf(
            bleGlob("Xenon_*HC*"),
            bleGlob("Xenon_CCB-U00-H*"),
            bleName("CCB-U00-HC"),
            bleGlob("1962h*"),
            bleGlob("1952h*"),
            bleGlob("1902h*"),
        ),
    )

    private fun omronHealthcare() = Fleet(
        id = "fleet-omron",
        name = "Omron",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Omron blood-pressure cuff or body-composition scale. Home / clinic health kit, not industrial Omron.",
        builtIn = true,
        rules = listOf(
            mfg(0x020E),
            bleName("OMRON"),
            bleGlob("OMRON*"),
            bleGlob("HEM-*"),
            bleGlob("BLESmart_*"),
        ),
    )

    private fun withings() = Fleet(
        id = "fleet-withings",
        name = "Withings",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Withings (Nokia Health) scale or BPM Connect cuff. Not a Nokia phone and not a Nokia ISP gateway.",
        builtIn = true,
        rules = listOf(
            bleName("Withings"),
            bleGlob("Withings*"),
            bleGlob("WBS0*"),
            bleName("BPM Connect"),
        ),
    )

    private fun dexcom() = Fleet(
        id = "fleet-dexcom",
        name = "Dexcom",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Dexcom continuous glucose monitor (G6 / G7). The company id is Dexcom's, Dexcom's service matches, or the Bluetooth name is Dexcom or DXCM plus two characters. Pattern match, not a patient.",
        builtIn = true,
        rules = listOf(
            bleName("Dexcom"),
            bleGlob("Dexcom*"),
            bleMfg(0x00D0),
            bleUuid("FEBC"),
            bleGlob("DXCM??"),
        ),
    )

    private fun samsungTv() = Fleet(
        id = "fleet-samsung-tv",
        name = "Samsung TV",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Samsung TV, soundbar, or Smart Monitor from the setup name. The name starts with [TV], [AV], or [Monitor] Samsung, or it says QLED, The Frame, Crystal UHD, CU7000, CU8000, Business TV, Hotel TV, or Smart Monitor. Phones, watches, and buds share Samsung's company id, so this row uses the name. Manufacturer data that starts with 4204 is a TV or soundbar.",
        builtIn = true,
        rules = listOf(
            bleGlob("[TV]*"),
            bleGlob("[AV]*"),
            bleGlob("[Monitor] Samsung*"),
            bleGlob("*QLED*"),
            bleGlob("*The Frame*"),
            bleGlob("*Crystal UHD*"),
            bleGlob("*CU7000*"),
            bleGlob("*CU8000*"),
            bleGlob("*Business TV*"),
            bleGlob("*Hotel TV*"),
            bleName("Smart Monitor"),
            bleMfgData(0x0075, "4204"),
        ),
    )

    private fun googleCast() = Fleet(
        id = "fleet-google-cast",
        name = "Google Cast",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Google Cast display, speaker, or Chromecast on service FEA0. The room name is whatever the owner typed. Nest cameras stay on Nest.",
        builtIn = true,
        rules = listOf(bleUuid("FEA0")),
    )

    private fun levoit() = Fleet(
        id = "fleet-levoit",
        name = "Levoit",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Levoit air purifier or humidifier. The name starts with LAP-, Core300, Core200, Core400, or LUH-. Espressif's company id is shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            bleGlob("LAP-*"),
            bleGlob("Core300*"),
            bleGlob("Core200*"),
            bleGlob("Core400*"),
            bleGlob("LUH-*"),
        ),
    )

    private fun melk() = Fleet(
        id = "fleet-melk",
        name = "MELK",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "MELK lamp. The name starts with MELK-.",
        builtIn = true,
        rules = listOf(bleGlob("MELK-*")),
    )

    private fun elkLed() = Fleet(
        id = "fleet-elk-led",
        name = "ELK LED strip",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "ELK RGB light-strip controller. The name starts with ELK-BLEDO or ELK-BLEDDM. The HID and Battery services are shared, and the manufacturer field is not a Bluetooth company id, so this row uses the name. MELK lamps stay on MELK.",
        builtIn = true,
        rules = listOf(
            bleGlob("ELK-BLEDO*"),
            bleGlob("ELK-BLEDDM*"),
        ),
    )

    private fun midea() = Fleet(
        id = "fleet-midea",
        name = "Midea",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Midea air conditioner. The company id is Midea's. A setup Wi-Fi name that starts with net_ac_ is this row. The advertisement name is often just net, and that word is not the rule.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x06A8),
            wifiGlob("net_ac_*"),
        ),
    )

    private fun zebra() = Fleet(
        id = "fleet-zebra",
        name = "Zebra",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Zebra scanner or printer on service FE79.",
        builtIn = true,
        rules = listOf(bleUuid("FE79")),
    )

    private fun jlab() = Fleet(
        id = "fleet-jlab",
        name = "JLab",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "JLab earbuds. A Bluetooth name that contains JLab is this row. The chip company id is shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            bleName("JLab"),
        ),
    )

    private fun escort() = Fleet(
        id = "fleet-escort",
        name = "Escort",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Escort radar detector on service B5E22DE9.",
        builtIn = true,
        rules = listOf(bleUuid("B5E22DE9-31EE-42AB-BE6A-9BE0837AA344")),
    )

    private fun gardPro() = Fleet(
        id = "fleet-gard-pro",
        name = "Gard Pro",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Gard Pro camera. The advertisement can spell Ultra as UItra.",
        builtIn = true,
        rules = listOf(bleGlob("Gard Pro*")),
    )

    private fun chb() = Fleet(
        id = "fleet-chb",
        name = "CHB",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Bluetooth name starting with CHB2020. The product is not identified. Service FFA0 is shared by other modules, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("CHB2020*")),
    )

    private fun vizio() = Fleet(
        id = "fleet-vizio",
        name = "Vizio",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Vizio TV or the Vizio app. The company id is Vizio's. A Wi-Fi name that starts with VIZIOCastDisplay is a Vizio TV. A Wi-Fi name that is VIZIOCastAudio plus four characters is a Vizio speaker.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0058),
            wifiGlob("VIZIOCastDisplay*"),
            wifiGlob("VIZIOCastAudio????"),
        ),
    )

    private fun owlet() = Fleet(
        id = "fleet-owlet",
        name = "Owlet",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Owlet baby monitor. Pattern match, not a patient.",
        builtIn = true,
        rules = listOf(bleUuid("C5163C4B-9B63-570D-A3A8-407716F04276")),
    )

    private fun tandem() = Fleet(
        id = "fleet-tandem",
        name = "Tandem",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Tandem t:slim insulin pump. Pattern match, not a patient.",
        builtIn = true,
        rules = listOf(bleUuid("FDFB")),
    )

    private fun sleepTracker() = Fleet(
        id = "fleet-sleeptracker",
        name = "SleepTracker",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Fullpower SleepTracker. The Bluetooth name starts with SleepTracker. The Wi-Fi name starts with Sleeptracker-. Pattern match, not a patient.",
        builtIn = true,
        rules = listOf(
            bleGlob("SleepTracker*"),
            wifiGlob("Sleeptracker-*"),
        ),
    )

    private fun whoop() = Fleet(
        id = "fleet-whoop",
        name = "WHOOP",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "WHOOP band. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(
            bleGlob("WHOOP*"),
            bleGlob("WBB5CP*"),
        ),
    )

    private fun soundcore() = Fleet(
        id = "fleet-soundcore",
        name = "soundcore",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "soundcore headphones.",
        builtIn = true,
        rules = listOf(bleGlob("soundcore*")),
    )

    private fun hume() = Fleet(
        id = "fleet-hume",
        name = "Hume",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Hume band. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(bleGlob("Hume*")),
    )

    private fun platco() = Fleet(
        id = "fleet-platco",
        name = "Platco",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Platco remote. The name is the rule. A shared remote company id and the generic alert service are not.",
        builtIn = true,
        rules = listOf(bleGlob("Platco*")),
    )

    private fun harpBt() = Fleet(
        id = "fleet-harpbt",
        name = "HarpBT",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Bluetooth name starting with HarpBT. The product is not identified.",
        builtIn = true,
        rules = listOf(bleGlob("HarpBT*")),
    )

    private fun gt201() = Fleet(
        id = "fleet-gt201",
        name = "GT201",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Bluetooth name starting with GT201. The product is not identified.",
        builtIn = true,
        rules = listOf(bleGlob("GT201*")),
    )

    private fun neewer() = Fleet(
        id = "fleet-neewer",
        name = "NEEWER",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "NEEWER light.",
        builtIn = true,
        rules = listOf(bleGlob("NEEWER*")),
    )

    private fun mai70() = Fleet(
        id = "fleet-70mai",
        name = "70mai",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "70mai dashcam.",
        builtIn = true,
        rules = listOf(glob("70mai*")),
    )

    private fun blackvue() = Fleet(
        id = "fleet-blackvue",
        name = "BlackVue",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "BlackVue dashcam.",
        builtIn = true,
        rules = listOf(glob("BlackVue*")),
    )

    private fun galaxyWatch() = Fleet(
        id = "fleet-galaxy-watch",
        name = "Galaxy Watch",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Samsung Galaxy Watch. Not a TV and not a SmartTag.",
        builtIn = true,
        rules = listOf(bleGlob("Galaxy Watch*")),
    )

    private fun galaxyBuds() = Fleet(
        id = "fleet-galaxy-buds",
        name = "Galaxy Buds",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Samsung Galaxy Buds. A Buds FE can leave the word Galaxy off the name.",
        builtIn = true,
        rules = listOf(
            bleGlob("Galaxy Buds*"),
            bleGlob("Buds FE*"),
        ),
    )

    private fun rnode() = Fleet(
        id = "fleet-rnode",
        name = "RNode (Reticulum)",
        enabled = true,
        colorIndex = Hue.MESH,
        kind = SignatureClass.MESH,
        matchAny = true,
        notes = "Open-source LoRa radio for the Reticulum network. The name is RNode plus four hex characters. BLE shows only when Bluetooth is on in the RNode config. A Wi-Fi network with the same name is its remote mode or setup console.",
        builtIn = true,
        rules = listOf(
            bleGlob("RNode ????"),
            wifiGlob("RNode ????"),
        ),
    )

    private fun hikmicroOptics() = Fleet(
        id = "fleet-hikmicro-optics",
        name = "HIKMICRO thermal optic",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "HIKMICRO thermal scope, monocular, or binocular with its hotspot on for the HIKMICRO Sight app. It can stream and record thermal video. Most owners are hunters. The suffix is its serial number. Not a Hikvision security camera.",
        builtIn = true,
        rules = listOf(wifiGlob("HIKMICRO_*")),
    )

    private fun pulsarOptics() = Fleet(
        id = "fleet-pulsar-optics",
        name = "Pulsar thermal / night-vision optic",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Pulsar thermal or digital night-vision scope, monocular, or binocular with Wi-Fi on for the Stream Vision app. It can stream and record video. Most owners are hunters. The number is the end of its serial.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Thermion2_????"),
            wifiGlob("Thermion_????"),
            wifiGlob("ThermionDuo_????"),
            wifiGlob("Helion2_????"),
            wifiGlob("Helion_????"),
            wifiGlob("Axion2_????"),
            wifiGlob("Axion_????"),
            wifiGlob("Krypton2_????"),
            wifiGlob("Krypton_????"),
            wifiGlob("Telos_????"),
            wifiGlob("Merger_????"),
            wifiGlob("Talion_????"),
            wifiGlob("Digex_????"),
            wifiGlob("Forward F_????"),
            wifiGlob("Accolade 2 LRF_????"),
            wifiGlob("Oryx_*"),
            wifiGlob("Symbion_*"),
        ),
    )

    private fun steinerBurrisThermal() = Fleet(
        id = "fleet-steiner-burris-thermal",
        name = "Steiner / Burris thermal optic",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Thermal handheld, scope, or clip-on built by Guide Sensmart for Steiner (Nighthunter, Thermal Commander) or Burris, with Wi-Fi on for the Steiner Connect or BurrisConnect app. It can stream and record thermal video. Most owners are hunters. The Steiner and Burris_BTH names are the rule. A short BTH, BTS, or BTC name is not.",
        builtIn = true,
        rules = listOf(
            wifiGlob("STEINER Thermal Handheld*"),
            wifiGlob("Nighthunter-*"),
            wifiGlob("Nighthunter C35*"),
            wifiGlob("Burris_BTH*"),
        ),
    )

    private fun steinerLrf() = Fleet(
        id = "fleet-steiner-lrf",
        name = "Steiner M830 LRF binocular",
        enabled = true,
        colorIndex = Hue.MILITARY,
        kind = SignatureClass.MILITARY,
        matchAny = true,
        notes = "Bluetooth transceiver on a Steiner M830rc X LRF or M830r LRF 1535 rangefinding binocular. It sends a lased distance, bearing, and elevation to the Steiner Connect app, an IFS riflescope, a Kestrel, a Garmin tactix, or ATAK. It shows up only around a measurement. Sold mainly to military users, also to police and some civilians.",
        attentionNote = "Military rangefinding binocular that can pass a lased target to ATAK. Name match while it is measuring. Not proof of who carries it. Look with your eyes.",
        builtIn = true,
        rules = listOf(
            bleGlob("LRF X*"),
            bleGlob("Steiner LRF X*"),
            bleGlob("LRF1535*"),
            bleGlob("Steiner LRF1535*"),
        ),
    )

    private fun phillipsConnect() = Fleet(
        id = "fleet-phillips-connect",
        name = "Phillips Connect",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Phillips Connect trailer camera or gateway. The company id is Phillips Connect. Serial names are not the rule.",
        builtIn = true,
        rules = listOf(bleMfg(0x087F)),
    )

    private fun acuityLighting() = Fleet(
        id = "fleet-acuity",
        name = "Acuity lighting",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Acuity Brands lighting on its service or company id. Not an Atrius cart tag.",
        builtIn = true,
        rules = listOf(
            bleUuid("7FC4C6D5-8FAB-452A-9871-8D707C939A6F"),
            bleMfg(0x0346),
        ),
    )

    private fun cobra() = Fleet(
        id = "fleet-cobra",
        name = "Cobra",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Cobra radar detector or dashcam on service 2A668FA4. Escort stays on its own row.",
        builtIn = true,
        rules = listOf(bleUuid("2A668FA4-2902-4468-8568-3EBE69A930A0")),
    )

    private fun jlgClearSky() = Fleet(
        id = "fleet-jlg-clearsky",
        name = "JLG ClearSky",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "JLG ClearSky Smart Fleet on an aerial lift. The company id is JLG Industries.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0753),
            bleGlob("ClearSky Smart Fleet"),
        ),
    )

    private fun gmPhoneAsKey() = Fleet(
        id = "fleet-gm-peps",
        name = "GM phone-as-key",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "GM phone-as-key. Service FE48, or a name that starts with GM_PEPS. The in-car hotspot stays on GM hotspot.",
        builtIn = true,
        rules = listOf(
            bleUuid("FE48"),
            bleGlob("GM_PEPS*"),
        ),
    )

    private fun lgAppliance() = Fleet(
        id = "fleet-lg-appliance",
        name = "LG appliance",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "LG oven, microwave, fridge, washer, air conditioner, soundbar, or speaker from the setup name. A Bluetooth name can start with LG S70TR, LG SH4, LG SPM2, LG CK43, LG CK99, LG CKM4, LG CL98, or LG S20A. LG's company id is shared, so this row uses the name. webOS TVs stay on LG webOS TV.",
        builtIn = true,
        rules = listOf(
            wifiGlob("[LG_Oven]*"),
            wifiGlob("[LG_MicrowaveOven]*"),
            wifiGlob("[LG_Refrigerator]*"),
            wifiGlob("[LG_Washer]*"),
            wifiGlob("[LG_Wall-Mount A/C]*"),
            wifiGlob("[LG_Window A/C]*"),
            bleGlob("LG_Speaker*"),
            bleGlob("LG S77S*"),
            bleGlob("LG S70TR*"),
            bleGlob("LG SH4*"),
            bleGlob("LG SPM2*"),
            bleGlob("LG CK43*"),
            bleGlob("LG CK99*"),
            bleGlob("LG CKM4*"),
            bleGlob("LG CL98*"),
            bleGlob("LG S20A*"),
        ),
    )

    private fun gliOpenSign() = Fleet(
        id = "fleet-gli-open",
        name = "GLI open sign",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.SIGNAGE,
        matchAny = true,
        notes = "Open LED sign. The name starts with GLI1050 or GLI1057. The Nordic UART service is shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            bleGlob("GLI1050*"),
            bleGlob("GLI1057*"),
        ),
    )

    private fun iosix() = Fleet(
        id = "fleet-iosix",
        name = "IOSiX",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "IOSiX electronic logging device in a truck. The name starts with IOSiX ELD on Wi-Fi or Bluetooth.",
        builtIn = true,
        rules = listOf(
            wifiGlob("IOSiX ELD*"),
            bleGlob("IOSiX ELD*"),
        ),
    )

    private fun rove() = Fleet(
        id = "fleet-rove",
        name = "Rove",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Rove dashcam. The name starts with ROVE.",
        builtIn = true,
        rules = listOf(
            glob("ROVE*"),
            glob("ROVE_*"),
        ),
    )

    private fun cardo() = Fleet(
        id = "fleet-cardo",
        name = "Cardo",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Cardo or Freecom motorcycle headset. The name is Cardo or starts with FREECOM.",
        builtIn = true,
        rules = listOf(
            bleGlob("FREECOM*"),
            bleGlob("Cardo"),
        ),
    )

    private fun mazda() = Fleet(
        id = "fleet-mazda",
        name = "Mazda",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Mazda head unit. The name matches Mazda and ends with _SPL.",
        builtIn = true,
        rules = listOf(wifiGlob("Mazda_*_SPL")),
    )

    private fun gree() = Fleet(
        id = "fleet-gree",
        name = "Gree",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Gree air conditioner. The name starts with GR-AC_. Realtek's company id is shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("GR-AC_*")),
    )

    private fun tozo() = Fleet(
        id = "fleet-tozo",
        name = "TOZO",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "TOZO earbuds. The name starts with TOZO.",
        builtIn = true,
        rules = listOf(bleGlob("TOZO*")),
    )

    private fun irobot() = Fleet(
        id = "fleet-irobot",
        name = "iRobot",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "iRobot Roomba or Braava. The company id is iRobot's. The serial-like name is not the rule.",
        builtIn = true,
        rules = listOf(bleMfg(0x0600)),
    )

    private fun lednetwf() = Fleet(
        id = "fleet-lednetwf",
        name = "LEDnetWF",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Zengge LED controller, also called Magic Home. The name starts with LEDnetWF. The Phyplus address is the chip, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("LEDnetWF*")),
    )

    private fun ezLynk() = Fleet(
        id = "fleet-ez-lynk",
        name = "EZ Lynk",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "EZ Lynk vehicle tuner hotspot. The Wi-Fi name starts with EZLYNK. The chip vendor is not the rule.",
        builtIn = true,
        rules = listOf(wifiGlob("EZLYNK*")),
    )

    private fun trackunit() = Fleet(
        id = "fleet-trackunit",
        name = "Trackunit",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Trackunit equipment tracker. The company id is Trackunit's. The generic alert service and the module address are not the rule.",
        builtIn = true,
        rules = listOf(bleMfg(0x086F)),
    )

    private fun oontz() = Fleet(
        id = "fleet-oontz",
        name = "OontZ",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "OontZ Bluetooth speaker. The name starts with OontZ. Cube Technologies is the module company id, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("OontZ*")),
    )

    private fun itag() = Fleet(
        id = "fleet-itag",
        name = "iTAG",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Generic key finder. The Bluetooth name is exactly iTAG. A longer name does not match.",
        builtIn = true,
        rules = listOf(bleGlob("iTAG")),
    )

    private fun viofo() = Fleet(
        id = "fleet-viofo",
        name = "VIOFO",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "VIOFO dashcam. The Wi-Fi name starts with VIOFO. It is on when the camera Wi-Fi is on.",
        builtIn = true,
        rules = listOf(wifiGlob("VIOFO*")),
    )

    private fun ufoDrone() = Fleet(
        id = "fleet-ufo-drone",
        name = "UFO drone",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Toy camera drone. The Wi-Fi name starts with WIFI_UFO or FLY-UFO-. It is on while the drone is powered. This phone does not hear the video.",
        builtIn = true,
        rules = listOf(
            wifiGlob("WIFI_UFO*"),
            wifiGlob("FLY-UFO-*"),
        ),
    )

    private fun contixoF22() = Fleet(
        id = "fleet-contixo-f22",
        name = "Contixo F22",
        enabled = true,
        colorIndex = Hue.DRONE,
        kind = SignatureClass.DRONE,
        matchAny = true,
        notes = "Contixo F22 toy camera drone. The Wi-Fi name starts with Contixo-F22-. It is on while the drone is powered. This phone does not hear the video.",
        builtIn = true,
        rules = listOf(wifiGlob("Contixo-F22-*")),
    )

    private fun airLift() = Fleet(
        id = "fleet-air-lift",
        name = "Air Lift",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Air Lift WirelessONE suspension manifold. The Bluetooth name starts with WirelessONE-.",
        builtIn = true,
        rules = listOf(bleGlob("WirelessONE-*")),
    )

    private fun blueParrott() = Fleet(
        id = "fleet-blueparrott",
        name = "BlueParrott",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "BlueParrott headset. The Bluetooth name starts with BlueParrott.",
        builtIn = true,
        rules = listOf(bleGlob("BlueParrott*")),
    )

    private fun danlaw() = Fleet(
        id = "fleet-danlaw",
        name = "Danlaw",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Danlaw DataLogger. The Bluetooth name is DL- plus ten characters.",
        builtIn = true,
        rules = listOf(bleGlob("DL-??????????")),
    )

    private fun directed() = Fleet(
        id = "fleet-directed",
        name = "Directed",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Directed remote start (Viper, Clifford, Python, or Autostart). The Bluetooth name starts with DEI-.",
        builtIn = true,
        rules = listOf(bleGlob("DEI-*")),
    )

    private fun dreo() = Fleet(
        id = "fleet-dreo",
        name = "Dreo",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Dreo fan or heater. The Bluetooth name starts with DREO.",
        builtIn = true,
        rules = listOf(bleGlob("DREO*")),
    )

    private fun gnHearing() = Fleet(
        id = "fleet-gn-hearing",
        name = "GN Hearing",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "GN Hearing aid (ReSound). The company id is GN Hearing's. Service FEFE is ReSound. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0089),
            bleUuid("FEFE"),
        ),
    )

    private fun starkey() = Fleet(
        id = "fleet-starkey",
        name = "Starkey",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Starkey hearing aid. The company id is Starkey's. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(bleMfg(0x00BA)),
    )

    private fun hearingAid() = Fleet(
        id = "fleet-hearing-aid",
        name = "Hearing aid",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Hearing aid. The appearance value says hearing aid. The Hearing Access service, Apple's hearing aid service, and Android's hearing aid streaming service count too. Side and fit show when the streaming advertisement carries them. Pattern match, not a person.",
        builtIn = true,
        decode = CatalogDecodes.hearingAid,
        rules = listOf(
            bleAppearance("0A40"),
            bleUuid("1854"),
            bleUuid("7D74F4BD-C74A-4431-862C-CCE884371592"),
            bleUuid("FDF0"),
        ),
    )

    private fun phonak() = Fleet(
        id = "fleet-phonak",
        name = "Phonak",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Phonak hearing aid. The default Bluetooth name is R-Phonak hearing aid or L-Phonak hearing aid. Only sent while the aid accepts new devices. A renamed aid does not match. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(
            bleGlob("R-Phonak hearing aid"),
            bleGlob("L-Phonak hearing aid"),
        ),
    )

    private fun sonnet3() = Fleet(
        id = "fleet-sonnet-3",
        name = "SONNET 3",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "MED-EL SONNET 3 audio processor. The Bluetooth name is SONNET 3 while it accepts a new phone. A renamed processor does not match. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(bleGlob("SONNET 3")),
    )

    private fun grundfos() = Fleet(
        id = "fleet-grundfos",
        name = "Grundfos",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Grundfos pump. The Bluetooth name starts with ALPHA HWR, or the name is Grundfos.",
        builtIn = true,
        rules = listOf(
            bleGlob("ALPHA HWR*"),
            bleGlob("Grundfos"),
        ),
    )

    private fun hughesNet() = Fleet(
        id = "fleet-hughesnet",
        name = "HughesNet",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "HughesNet satellite gateway. The Wi-Fi name starts with HughesNet or HNS_.",
        builtIn = true,
        rules = listOf(
            wifiGlob("HughesNet*"),
            wifiGlob("HNS_*"),
        ),
    )

    private fun ifit() = Fleet(
        id = "fleet-ifit",
        name = "iFIT",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "NordicTrack, ProForm, or iFIT machine. The company id is Icon Health and Fitness.",
        builtIn = true,
        rules = listOf(bleMfg(0x01A5)),
    )

    private fun concept2() = Fleet(
        id = "fleet-concept2",
        name = "Concept2",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Concept2 rower, ski machine, or bike with a PM5 monitor. The Bluetooth name is PM5, or PM5 followed by a space and the serial.",
        builtIn = true,
        rules = listOf(
            bleGlob("PM5"),
            bleGlob("PM5 *"),
            bleUuid("CE060000-43E5-11E4-916C-0800200C9A66"),
        ),
    )

    private fun keiser() = Fleet(
        id = "fleet-keiser",
        name = "Keiser",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Keiser M Series bike. The company id is Keiser. A newer display name starts with M3iS or M3i#.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0102),
            bleGlob("M3iS*"),
            bleGlob("M3i#*"),
        ),
    )

    private fun lifeFitness() = Fleet(
        id = "fleet-life-fitness",
        name = "Life Fitness",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Life Fitness treadmill, bike, or elliptical. The Bluetooth name is LF1 followed by the radio address and three digits.",
        builtIn = true,
        rules = listOf(bleGlob("LF1???????????????")),
    )

    private fun rainBird() = Fleet(
        id = "fleet-rain-bird",
        name = "Rain Bird",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Rain Bird irrigation controller. The Wi-Fi hotspot name starts with RAINBIRD.",
        builtIn = true,
        rules = listOf(wifiGlob("RAINBIRD*")),
    )

    private fun rockfordFosgate() = Fleet(
        id = "fleet-rockford-fosgate",
        name = "Rockford Fosgate",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Rockford Fosgate marine receiver. The Bluetooth name is PMX-1.",
        builtIn = true,
        rules = listOf(bleGlob("PMX-1")),
    )

    private fun veepeak() = Fleet(
        id = "fleet-veepeak",
        name = "Veepeak",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Veepeak OBD adapter. The Bluetooth name is VEEPEAK.",
        builtIn = true,
        rules = listOf(bleGlob("VEEPEAK")),
    )

    private fun kia() = Fleet(
        id = "fleet-kia",
        name = "Kia",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Kia in-car hotspot. A Wi-Fi name starts with Kia_. A Bluetooth name starts with Kia followed by a space. Nokia does not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Kia_*"),
            bleGlob("Kia *"),
        ),
    )

    private fun kuna() = Fleet(
        id = "fleet-kuna",
        name = "Kuna",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Kuna porch-light camera. The Bluetooth name starts with Kuna. Not a roadside pole.",
        builtIn = true,
        rules = listOf(bleGlob("Kuna*")),
    )

    private fun lighthouse() = Fleet(
        id = "fleet-lighthouse",
        name = "Lighthouse",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "SteamVR Lighthouse base station. The Bluetooth name starts with LHB-. Valve's company id is not the rule.",
        builtIn = true,
        rules = listOf(bleGlob("LHB-*")),
    )

    private fun lippert() = Fleet(
        id = "fleet-lippert",
        name = "Lippert",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Lippert OneControl. The Bluetooth name starts with LCIRemote.",
        builtIn = true,
        rules = listOf(bleGlob("LCIRemote*")),
    )

    private fun optimum() = Fleet(
        id = "fleet-optimum",
        name = "Optimum",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Optimum or Altice gateway. The Wi-Fi name starts with MyOptimum, MyAltice, or OptimumWiFi, or the name contains optimumwifi.",
        builtIn = true,
        rules = listOf(
            wifiGlob("MyOptimum*"),
            wifiGlob("MyAltice*"),
            wifiGlob("OptimumWiFi*"),
            wifiName("optimumwifi"),
        ),
    )

    private fun otodata() = Fleet(
        id = "fleet-otodata",
        name = "Otodata",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Otodata propane or fuel tank monitor. The company id is Otodata's, or the Bluetooth name starts with TM5040 followed by a space.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x03B1),
            bleGlob("TM5040 *"),
        ),
    )

    private fun prepWizard() = Fleet(
        id = "fleet-prepwizard",
        name = "PrepWizard",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "PrepWizard kitchen label printer. The Bluetooth name starts with PrepWizard.",
        builtIn = true,
        rules = listOf(bleGlob("PrepWizard*")),
    )

    private fun procon() = Fleet(
        id = "fleet-procon",
        name = "Procon",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Procon Arrow-Q dealer or finance vehicle tracker. The company id is Procon's, or the Bluetooth name starts with ArrowQ. Pattern match, not that car.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0BD3),
            bleGlob("ArrowQ*"),
        ),
    )

    private fun pura() = Fleet(
        id = "fleet-pura",
        name = "Pura",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Pura diffuser. The company id is Pura's, or the Bluetooth name starts with Pura- or PCar-.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0BD8),
            bleGlob("Pura-*"),
            bleGlob("PCar-*"),
        ),
    )

    private fun redtiger() = Fleet(
        id = "fleet-redtiger",
        name = "Redtiger",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Redtiger dashcam. The Wi-Fi name starts with REDTIGER-.",
        builtIn = true,
        rules = listOf(wifiGlob("REDTIGER-*")),
    )

    private fun resMed() = Fleet(
        id = "fleet-resmed",
        name = "ResMed",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "ResMed sleep machine. The company id is ResMed's, or the Bluetooth name starts with ResMed followed by a space. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x038D),
            bleGlob("ResMed *"),
        ),
    )

    private fun rinnai() = Fleet(
        id = "fleet-rinnai",
        name = "Rinnai",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Rinnai water heater. The Bluetooth name starts with Rinnai followed by a space.",
        builtIn = true,
        rules = listOf(bleGlob("Rinnai *")),
    )

    private fun sennheiser() = Fleet(
        id = "fleet-sennheiser",
        name = "Sennheiser",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Sennheiser headphones or an AMBEO soundbar. The company id is Sennheiser's, or the Bluetooth name is Sennheiser, MOMENTUM 4, MOMENTUM TW 4, or AMBEO Soundbar.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0494),
            bleName("Sennheiser"),
            bleName("AMBEO Soundbar"),
            bleGlob("MOMENTUM 4"),
            bleGlob("MOMENTUM TW 4"),
        ),
    )

    private fun sonicWall() = Fleet(
        id = "fleet-sonicwall",
        name = "SonicWall",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "SonicWall access point or firewall. The Wi-Fi name starts with SonicWall.",
        builtIn = true,
        rules = listOf(wifiGlob("SonicWall*")),
    )

    private fun soundstream() = Fleet(
        id = "fleet-soundstream",
        name = "Soundstream",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Soundstream Nimbus speaker table. The Bluetooth name starts with ST-NIMBUS, or the manufacturer data starts with SOUNDTABLE.",
        builtIn = true,
        rules = listOf(
            bleGlob("ST-NIMBUS*"),
            bleMfgData(0x1006, "534F554E445441424C45"),
        ),
    )

    private fun toastPos() = Fleet(
        id = "fleet-toast",
        name = "Toast",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Toast point-of-sale Wi-Fi. The name ends with _TOAST.",
        builtIn = true,
        rules = listOf(wifiGlob("*_TOAST")),
    )

    private fun turtleBeach() = Fleet(
        id = "fleet-turtle-beach",
        name = "Turtle Beach",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Turtle Beach headset. The company id is Turtle Beach's, or the Bluetooth name starts with No Connect TB followed by a space.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x00D9),
            bleGlob("No Connect TB *"),
        ),
    )

    private fun ubee() = Fleet(
        id = "fleet-ubee",
        name = "Ubee",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Ubee cable gateway. The Wi-Fi name starts with Ubee.",
        builtIn = true,
        rules = listOf(wifiGlob("Ubee*")),
    )

    private fun victron() = Fleet(
        id = "fleet-victron",
        name = "Victron",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Victron solar controller, shunt, or GX monitor, common on an RV or a boat. The company id matches when the manufacturer data starts with 10. That advertisement names the model when the product id is known. Voltage and the other readings stay encrypted. The Bluetooth name starts with SmartSolar, SmartShunt, or Cerbo GX, or the Wi-Fi name starts with venus-HQ.",
        builtIn = true,
        rules = listOf(
            // Instant-readout frames start with 10. The model name is the next two bytes when that product id is known.
            bleMfgData(0x02E1, "10"),
            bleGlob("SmartSolar *"),
            bleGlob("SmartShunt *"),
            bleGlob("Cerbo GX *"),
            wifiGlob("venus-HQ*"),
        ),
    )

    private fun vivint() = Fleet(
        id = "fleet-vivint",
        name = "Vivint",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Vivint hub or doorbell camera. Residential alarm gear, not a municipal pole. The company id is Vivint's, or the Bluetooth name starts with VIVINT-HUB-, DBC350_, or HALIBUT2-.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0DE8),
            bleGlob("VIVINT-HUB-*"),
            bleGlob("DBC350_*"),
            bleGlob("HALIBUT2-*"),
        ),
    )

    private fun airWeigh() = Fleet(
        id = "fleet-air-weigh",
        name = "Air-Weigh",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Air-Weigh truck or trailer scale. The company id is Air-Weigh's.",
        builtIn = true,
        rules = listOf(bleMfg(0x0A30)),
    )

    private fun amazfit() = Fleet(
        id = "fleet-amazfit",
        name = "Amazfit",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Amazfit watch. The Bluetooth name starts with Amazfit. Huami's company id is shared with other watches, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("Amazfit*")),
    )

    private fun calamp() = Fleet(
        id = "fleet-calamp",
        name = "CalAmp",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "CalAmp LMU fleet gateway. The Bluetooth name starts with LMU_.",
        builtIn = true,
        rules = listOf(bleGlob("LMU_*")),
    )

    /** The address block is the whole vendor. Both rules are required. */
    private fun maxtrackMxt144() = Fleet(
        id = "fleet-mxt144",
        name = "Maxtrack MXT-144",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = false,
        notes = "Maxtrack vehicle tracker. The Bluetooth name is MXT-144 plus seven characters, and the address starts with 44:34:8F. Both are required.",
        attentionNote = "Maxtrack vehicle fleet management tracker. Fixed ID, so the same unit is recognizable across sessions. A match means this name pattern was heard, not who owns the vehicle. Follow local laws.",
        builtIn = true,
        rules = listOf(
            bleGlob("MXT-144???????"),
            MatchRule(RuleKind.OUI, text = "44:34:8F", radio = RadioKind.BLE),
        ),
    )

    private fun coros() = Fleet(
        id = "fleet-coros",
        name = "COROS",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "COROS GPS watch. The Bluetooth name starts with COROS followed by a space.",
        builtIn = true,
        rules = listOf(bleGlob("COROS *")),
    )

    private fun dualIplug() = Fleet(
        id = "fleet-dual-iplug",
        name = "Dual iPlug",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Dual Electronics car stereo. The Bluetooth name starts with Dual iPlug or SmartBT iPlug.",
        builtIn = true,
        rules = listOf(
            bleGlob("Dual iPlug*"),
            bleGlob("SmartBT iPlug*"),
        ),
    )

    private fun ecolab() = Fleet(
        id = "fleet-ecolab",
        name = "Ecolab",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Ecolab pest or hygiene monitor. The company id is Ecolab's. The two-letter name SP is not the rule.",
        builtIn = true,
        rules = listOf(bleMfg(0x0BB0)),
    )

    private fun eufyLock() = Fleet(
        id = "fleet-eufy-lock",
        name = "eufy Smart Lock",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "eufy smart lock. The Bluetooth name starts with T8502_. A camera named eufy stays on eufy Security.",
        builtIn = true,
        rules = listOf(bleGlob("T8502_*")),
    )

    private fun invue() = Fleet(
        id = "fleet-invue",
        name = "InVue",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "InVue retail display lock. The company id is InVue's.",
        builtIn = true,
        rules = listOf(bleMfg(0x0AB1)),
    )

    private fun oxxo() = Fleet(
        id = "fleet-oxxo",
        name = "OXXO",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "OXXO store Wi-Fi. The name is OXXO-Orders or OXXO-Appliance.",
        builtIn = true,
        rules = listOf(
            wifiGlob("OXXO-Orders"),
            wifiGlob("OXXO-Appliance"),
        ),
    )

    private fun scenxus() = Fleet(
        id = "fleet-scenxus",
        name = "ScenXus",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Prolitec ScenXus scent diffuser. The Wi-Fi name starts with ScenXus-.",
        builtIn = true,
        rules = listOf(wifiGlob("ScenXus-*")),
    )

    private fun simplisafe() = Fleet(
        id = "fleet-simplisafe",
        name = "SimpliSafe",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "SimpliSafe home alarm or camera. Residential security gear, not a municipal pole. The company id is SimpliSafe's.",
        builtIn = true,
        rules = listOf(bleMfg(0x06B1)),
    )

    private fun skullcandy() = Fleet(
        id = "fleet-skullcandy",
        name = "Skullcandy",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Skullcandy speaker or earbuds. The Bluetooth name starts with Skullcandy, or with SKDY followed by a space, or it is Crusher Evo, SMOKIN' BUDS 360-BLE, or DIME 360-BLE. A Crusher Evo that also advertises a Tile service stays on Tile too.",
        builtIn = true,
        rules = listOf(
            bleGlob("Skullcandy*"),
            bleGlob("SKDY *"),
            bleGlob("Crusher Evo"),
            bleGlob("SMOKIN' BUDS 360-BLE"),
            bleGlob("DIME 360-BLE"),
        ),
    )

    private fun smartWave() = Fleet(
        id = "fleet-smart-wave",
        name = "Smart Wave",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Smart Wave connected rodent trap. The company id is Smart Wave's. The two-letter name BG is not the rule.",
        builtIn = true,
        rules = listOf(bleMfg(0x07CD)),
    )

    private fun starMicronics() = Fleet(
        id = "fleet-star-micronics",
        name = "Star Micronics",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Star Micronics receipt printer. The company id is Star Micronics', or the Bluetooth name starts with TSP100.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x01B0),
            bleGlob("TSP100*"),
        ),
    )

    private fun trimble() = Fleet(
        id = "fleet-trimble",
        name = "Trimble",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Trimble survey receiver. The Bluetooth name starts with Trimble followed by a space. Trimble's company id covers the rest of the company, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("Trimble *")),
    )

    private fun typeSLed() = Fleet(
        id = "fleet-type-s-led",
        name = "Type S LED",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Type S automotive LED controller. The Bluetooth name starts with TYPE_S_LED_.",
        builtIn = true,
        rules = listOf(bleGlob("TYPE_S_LED_*")),
    )

    private fun vantrue() = Fleet(
        id = "fleet-vantrue",
        name = "Vantrue",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Vantrue dashcam Wi-Fi. The name starts with VANTRUE_, or it has _VANTRUE_ in the name, such as E1 Lite_VANTRUE_. It is on while the camera Wi-Fi is switched on.",
        builtIn = true,
        rules = listOf(
            wifiGlob("VANTRUE_*"),
            wifiGlob("*_VANTRUE_*"),
        ),
    )

    private fun wqScooter() = Fleet(
        id = "fleet-wq-scooter",
        name = "WQ scooter",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Electric scooter dashboard. The Bluetooth name starts with WQ-87X or WQ-88X. The cycling speed service and the Espressif address are shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            bleGlob("WQ-87X*"),
            bleGlob("WQ-88X*"),
        ),
    )

    private fun clickShare() = Fleet(
        id = "fleet-clickshare",
        name = "ClickShare",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Barco ClickShare meeting-room display. The Wi-Fi name contains ClickShare-.",
        builtIn = true,
        rules = listOf(wifiGlob("*ClickShare-*")),
    )

    private fun driveri() = Fleet(
        id = "fleet-driveri",
        name = "Driveri",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Netradyne Driveri dashcam. The Wi-Fi name starts with Driveri: or Driveri VBUS:. The Espressif address is shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Driveri:*"),
            wifiGlob("Driveri VBUS:*"),
        ),
    )

    private fun marquardt() = Fleet(
        id = "fleet-marquardt",
        name = "Marquardt",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Marquardt key fob. The Bluetooth name is MQFOB.",
        builtIn = true,
        rules = listOf(bleGlob("MQFOB")),
    )

    private fun peztio() = Fleet(
        id = "fleet-peztio",
        name = "Peztio",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Peztio dashcam. The Wi-Fi name starts with Peztio-.",
        builtIn = true,
        rules = listOf(wifiGlob("Peztio-*")),
    )

    private fun triones() = Fleet(
        id = "fleet-triones",
        name = "Triones",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Triones light controller. The Bluetooth name starts with Triones- or Triones:. The light services are shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            bleGlob("Triones-*"),
            bleGlob("Triones:*"),
        ),
    )

    private fun typeSDvr() = Fleet(
        id = "fleet-type-s-dvr",
        name = "Type S DVR",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Type S dashcam. The Wi-Fi name starts with TYPE_S_DVR. The Type S LED controller stays on its own row.",
        builtIn = true,
        rules = listOf(wifiGlob("TYPE_S_DVR*")),
    )

    private fun komatsu() = Fleet(
        id = "fleet-komatsu",
        name = "Komatsu",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Komatsu haul truck. The Wi-Fi name starts with HM400-5-.",
        builtIn = true,
        rules = listOf(wifiGlob("HM400-5-*")),
    )

    private fun caterpillar() = Fleet(
        id = "fleet-caterpillar",
        name = "Caterpillar",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Caterpillar machine. The Bluetooth name starts with CATBTNT-.",
        builtIn = true,
        rules = listOf(bleGlob("CATBTNT-*")),
    )

    private fun fixd() = Fleet(
        id = "fleet-fixd",
        name = "FIXD",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "FIXD OBD adapter. The Bluetooth name is FIXD.",
        builtIn = true,
        rules = listOf(bleGlob("FIXD")),
    )

    private fun equipmentShare() = Fleet(
        id = "fleet-equipmentshare",
        name = "EquipmentShare",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "EquipmentShare equipment tracker. The Wi-Fi name starts with EquipmentShare and a space.",
        builtIn = true,
        rules = listOf(wifiGlob("EquipmentShare *")),
    )

    private fun banks() = Fleet(
        id = "fleet-banks",
        name = "Banks",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Banks pedal tuner or gauge. The Bluetooth name starts with Pedal Monster, or with iDash and a space.",
        builtIn = true,
        rules = listOf(
            bleGlob("Pedal Monster*"),
            bleGlob("iDash *"),
        ),
    )

    private fun furrion() = Fleet(
        id = "fleet-furrion",
        name = "Furrion",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Furrion RV stereo. The Bluetooth name starts with DV3300-.",
        builtIn = true,
        rules = listOf(bleGlob("DV3300-*")),
    )

    private fun cfmoto() = Fleet(
        id = "fleet-cfmoto",
        name = "CFMOTO",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "CFMOTO motorcycle or side-by-side. The Bluetooth name starts with CFMOTO-.",
        builtIn = true,
        rules = listOf(bleGlob("CFMOTO-*")),
    )

    private fun kenwoodDashcam() = Fleet(
        id = "fleet-kenwood-dashcam",
        name = "Kenwood dashcam",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Kenwood dashcam. The Bluetooth name starts with DRV-A. The Kenwood headset stays on its own row.",
        builtIn = true,
        rules = listOf(bleGlob("DRV-A*")),
    )

    private fun ingenico() = Fleet(
        id = "fleet-ingenico",
        name = "Ingenico",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Ingenico card reader. The Bluetooth name starts with MOB55-.",
        builtIn = true,
        rules = listOf(bleGlob("MOB55-*")),
    )

    private fun stripe() = Fleet(
        id = "fleet-stripe",
        name = "Stripe",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Stripe card reader. The Bluetooth name starts with STRM2.",
        builtIn = true,
        rules = listOf(bleGlob("STRM2*")),
    )

    private fun exfo() = Fleet(
        id = "fleet-exfo",
        name = "EXFO",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "EXFO fiber inspection scope. The Bluetooth name starts with FIP-500-.",
        builtIn = true,
        rules = listOf(bleGlob("FIP-500-*")),
    )

    private fun onset() = Fleet(
        id = "fleet-onset",
        name = "Onset",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Onset HOBO data logger. The company id is Onset's.",
        builtIn = true,
        rules = listOf(bleMfg(0x00C5)),
    )

    private fun teltonika() = Fleet(
        id = "fleet-teltonika",
        name = "Teltonika",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Teltonika router. The Wi-Fi name is a RUT model name plus the radio id.",
        builtIn = true,
        rules = listOf(
            wifiGlob("RUT95?_????"),
            wifiGlob("RUT24?_????"),
            wifiGlob("RUTX??_????*"),
            wifiGlob("RUT_????_2G"),
            wifiGlob("RUT_????_5G"),
        ),
    )

    private fun blink() = Fleet(
        id = "fleet-blink",
        name = "Blink",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Blink camera. The Wi-Fi name is BLINK- plus four characters.",
        builtIn = true,
        rules = listOf(wifiGlob("BLINK-????")),
    )

    private fun ceretone() = Fleet(
        id = "fleet-ceretone",
        name = "Ceretone",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Ceretone hearing aid. The Bluetooth name starts with Ceretone and a space. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(bleGlob("Ceretone *")),
    )

    private fun widex() = Fleet(
        id = "fleet-widex",
        name = "Widex",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Widex hearing aid. The company id is Widex's, or the Bluetooth name starts with COM-DEX and a space. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x01E0),
            bleGlob("COM-DEX *"),
        ),
    )

    private fun fiCollar() = Fleet(
        id = "fleet-fi",
        name = "Fi",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.FINDER,
        matchAny = true,
        notes = "Fi dog collar. The Bluetooth name starts with Fi-FC.",
        builtIn = true,
        rules = listOf(bleGlob("Fi-FC*")),
    )

    private fun pitBoss() = Fleet(
        id = "fleet-pit-boss",
        name = "Pit Boss",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Pit Boss pellet grill. The Bluetooth name starts with PBL3-, PBM-, PBM2-, PBT-, or PBG-.",
        builtIn = true,
        rules = listOf(
            bleGlob("PBL3-*"),
            bleGlob("PBM-*"),
            bleGlob("PBM2-*"),
            bleGlob("PBT-*"),
            bleGlob("PBG-*"),
        ),
    )

    private fun enphase() = Fleet(
        id = "fleet-enphase",
        name = "Enphase",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Enphase battery or gateway. The Wi-Fi name starts with Enpower/, Envoy /, or Encharg/.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Enpower/*"),
            wifiGlob("Envoy /*"),
            wifiGlob("Encharg/*"),
        ),
    )

    private fun modernForms() = Fleet(
        id = "fleet-modern-forms",
        name = "Modern Forms",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Modern Forms ceiling fan. The Wi-Fi name starts with ModernFormsFan_.",
        builtIn = true,
        rules = listOf(wifiGlob("ModernFormsFan_*")),
    )

    private fun sleepNumber() = Fleet(
        id = "fleet-sleep-number",
        name = "Sleep Number",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Sleep Number bed. The Bluetooth name starts with Smart bed and a space.",
        builtIn = true,
        rules = listOf(bleGlob("Smart bed *")),
    )

    private fun ankerSolix() = Fleet(
        id = "fleet-anker-solix",
        name = "Anker SOLIX",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Anker SOLIX power station. The Bluetooth name starts with SOLIX and a space, or with Anker SOLIX.",
        builtIn = true,
        rules = listOf(
            bleGlob("SOLIX *"),
            bleGlob("Anker SOLIX*"),
        ),
    )

    private fun ecoFlow() = Fleet(
        id = "fleet-ecoflow",
        name = "EcoFlow",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "EcoFlow power station. The Bluetooth name starts with EF-R3, or the manufacturer data starts with 13. The model code shows.",
        builtIn = true,
        decode = CatalogDecodes.ecoFlow,
        rules = listOf(
            bleGlob("EF-R3*"),
            bleMfgData(0xB5B5, "13"),
        ),
    )

    private fun thermoPro() = Fleet(
        id = "fleet-thermopro",
        name = "ThermoPro",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "ThermoPro thermometer or hygrometer. The Bluetooth name starts with TP35 and includes a parenthetical id.",
        builtIn = true,
        rules = listOf(bleGlob("TP35* (*)")),
    )

    private fun isoTunes() = Fleet(
        id = "fleet-isotunes",
        name = "ISOtunes",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "ISOtunes hearing protection. The Bluetooth name starts with ISOtunes and a space.",
        builtIn = true,
        rules = listOf(bleGlob("ISOtunes *")),
    )

    private fun altec() = Fleet(
        id = "fleet-altec",
        name = "Altec",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Altec speaker. The Bluetooth name starts with al hydra.",
        builtIn = true,
        rules = listOf(bleGlob("al hydra*")),
    )

    private fun yamahaAv() = Fleet(
        id = "fleet-yamaha-av",
        name = "Yamaha AV",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Yamaha AV receiver. The Bluetooth name starts with YamahaAV.",
        builtIn = true,
        rules = listOf(bleGlob("YamahaAV*")),
    )

    private fun yamahaCcu() = Fleet(
        id = "fleet-yamaha-ccu",
        name = "Yamaha CCU",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Yamaha motorcycle communication unit. The Bluetooth name starts with YSCCU_. The Yamaha AV receiver is a different row.",
        builtIn = true,
        rules = listOf(bleGlob("YSCCU_*")),
    )

    private fun openpath() = Fleet(
        id = "fleet-openpath",
        name = "Openpath",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Openpath door reader. The service is Openpath's.",
        builtIn = true,
        rules = listOf(bleUuid("FE04")),
    )

    private fun omnipod() = Fleet(
        id = "fleet-omnipod",
        name = "Omnipod",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Omnipod insulin pump. The company id is Insulet's. Pattern match, not a person.",
        builtIn = true,
        rules = listOf(bleMfg(0x0360)),
    )

    private fun cycliq() = Fleet(
        id = "fleet-cycliq",
        name = "Cycliq",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Cycliq bike camera. The Bluetooth name starts with FLY12_.",
        builtIn = true,
        rules = listOf(bleGlob("FLY12_*")),
    )

    private fun nightOwl() = Fleet(
        id = "fleet-night-owl",
        name = "Night Owl",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Night Owl recorder. The Wi-Fi name is NVR plus twelve characters.",
        builtIn = true,
        rules = listOf(wifiGlob("NVR????????????")),
    )

    private fun philipsHue() = Fleet(
        id = "fleet-philips-hue",
        name = "Philips Hue",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Philips Hue lamp. The service is Hue's, or the Bluetooth name starts with Hue color lamp or Hue white.",
        builtIn = true,
        rules = listOf(
            bleUuid("FE0F"),
            bleGlob("Hue color lamp*"),
            bleGlob("Hue white*"),
        ),
    )

    private fun quietCool() = Fleet(
        id = "fleet-quietcool",
        name = "QuietCool",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "QuietCool attic fan. The Bluetooth name starts with ATTICFAN_.",
        builtIn = true,
        rules = listOf(bleGlob("ATTICFAN_*")),
    )

    private fun winix() = Fleet(
        id = "fleet-winix",
        name = "Winix",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Winix air purifier. The Wi-Fi name starts with AT_401_WIN_.",
        builtIn = true,
        rules = listOf(wifiGlob("AT_401_WIN_*")),
    )

    private fun brother() = Fleet(
        id = "fleet-brother",
        name = "Brother",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Brother printer. The Wi-Fi name is DIRECT-, two characters, then MFC-, or DIRECT-, five characters, then _QL-1110NWB. A Bluetooth name that starts with RJ-4230B_ is a RuggedJet printer.",
        builtIn = true,
        rules = listOf(
            wifiGlob("DIRECT-??MFC-*"),
            wifiGlob("DIRECT-?????_QL-1110NWB"),
            bleGlob("RJ-4230B_*"),
        ),
    )

    private fun scanSnap() = Fleet(
        id = "fleet-scansnap",
        name = "ScanSnap",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "ScanSnap scanner. The Wi-Fi name starts with iX500- or iX1600-. iX100 and iX1500 do not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("iX500-*"),
            wifiGlob("iX1600-*"),
        ),
    )

    private fun kodakInstant() = Fleet(
        id = "fleet-kodak-instant",
        name = "Kodak",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Kodak instant printer. The Bluetooth name starts with Kodak Instant-.",
        builtIn = true,
        rules = listOf(bleGlob("Kodak Instant-*")),
    )

    private fun dbit() = Fleet(
        id = "fleet-dbit",
        name = "Dbit",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Dbit gateway. The Wi-Fi name starts with Dbit_2.4G_ or Dbit_5G_.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Dbit_2.4G_*"),
            wifiGlob("Dbit_5G_*"),
        ),
    )

    private fun ryoko() = Fleet(
        id = "fleet-ryoko",
        name = "Ryoko",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.ISP,
        matchAny = true,
        notes = "Ryoko hotspot. The Wi-Fi name is Ryoko_ plus four characters.",
        builtIn = true,
        rules = listOf(wifiGlob("Ryoko_????")),
    )

    private fun razer() = Fleet(
        id = "fleet-razer",
        name = "Razer",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Razer audio. The Bluetooth name starts with Razer and a space.",
        builtIn = true,
        rules = listOf(bleGlob("Razer *")),
    )

    private fun ionAudio() = Fleet(
        id = "fleet-ion-audio",
        name = "ION Audio",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "ION Audio speaker. The Bluetooth name starts with Total PA and a space, or it is Power Glow 300_Ble.",
        builtIn = true,
        rules = listOf(
            bleGlob("Total PA *"),
            bleGlob("Power Glow 300_Ble"),
        ),
    )

    private fun canon() = Fleet(
        id = "fleet-canon",
        name = "Canon",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Canon camera from the setup name. The Bluetooth name is EOSR50V_ plus six characters, G7Xm3_ plus more, or the exact names EOSM50 or SX740. Canon's company id is shared with other Canon gear, so this row uses the name.",
        builtIn = true,
        rules = listOf(
            bleGlob("EOSR50V_??????"),
            bleGlob("EOSM50"),
            bleGlob("SX740"),
            bleGlob("G7Xm3_*"),
        ),
    )

    private fun square() = Fleet(
        id = "fleet-square",
        name = "Square",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Square card reader. The Bluetooth name is Square Reader plus a space and four digits. Stripe readers stay on Stripe.",
        builtIn = true,
        rules = listOf(bleGlob("Square Reader ????")),
    )

    private fun guardian() = Fleet(
        id = "fleet-guardian",
        name = "Guardian",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Guardian beacon. The Bluetooth name starts with Guardian# or with Guardian, a space, and #.",
        builtIn = true,
        rules = listOf(
            bleGlob("Guardian#*"),
            bleGlob("Guardian #*"),
        ),
    )

    private fun uberBeacon() = Fleet(
        id = "fleet-uber-beacon",
        name = "Uber Beacon",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Uber location beacon. The Bluetooth name is Uber Beacon.",
        builtIn = true,
        rules = listOf(bleGlob("Uber Beacon")),
    )

    private fun miniAtmosphere() = Fleet(
        id = "fleet-mini-atmosphere",
        name = "Mini-Atmosphere",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Atmosphere Mini air purifier. The Bluetooth name is Mini-Atmosphere.",
        builtIn = true,
        rules = listOf(bleGlob("Mini-Atmosphere")),
    )

    private fun amcrest() = Fleet(
        id = "fleet-amcrest",
        name = "Amcrest",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Amcrest camera. The Wi-Fi name starts with DAP-AMC. That name is the setup hotspot, and it is often off.",
        builtIn = true,
        rules = listOf(wifiGlob("DAP-AMC*")),
    )

    private fun cloudEdge() = Fleet(
        id = "fleet-cloudedge",
        name = "CloudEdge",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "CloudEdge camera. The Wi-Fi name starts with STRN_. That name is the setup hotspot, and it is often off.",
        builtIn = true,
        rules = listOf(wifiGlob("STRN_*")),
    )

    private fun fosBaby() = Fleet(
        id = "fleet-fosbaby",
        name = "FosBaby",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Foscam FosBaby camera. The Wi-Fi name starts with Fosbaby_. That name is the setup hotspot, and it is often off.",
        builtIn = true,
        rules = listOf(wifiGlob("Fosbaby_*")),
    )

    private fun kasaCam() = Fleet(
        id = "fleet-kasa-cam",
        name = "Kasa Cam",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "TP-Link Kasa camera. The Wi-Fi name starts with Kasa_Cam_. That name is the setup hotspot, and it is often off.",
        builtIn = true,
        rules = listOf(wifiGlob("Kasa_Cam_*")),
    )

    private fun ycc365() = Fleet(
        id = "fleet-ycc365",
        name = "YCC365 Plus",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "YCC365 Plus camera. The Wi-Fi name starts with CLOUDCAM_. That name is the setup hotspot, and it is often off.",
        builtIn = true,
        rules = listOf(wifiGlob("CLOUDCAM_*")),
    )

    private fun polara() = Fleet(
        id = "fleet-polara",
        name = "Polara",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Polara pedestrian push button. It matches either service from the capture. The intersection name is not the rule.",
        builtIn = true,
        rules = listOf(
            uuid("60054001-F97C-C5A3-9941-1C799C307DDF"),
            uuid("5EE1B93C-3DF6-11E4-9D9F-164230D1DF67"),
        ),
    )

    private fun johnsonControls() = Fleet(
        id = "fleet-johnson-controls",
        name = "Johnson Controls",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Johnson Controls rooftop controller. The Bluetooth name starts with JCI-SE-. The company id is not the rule.",
        builtIn = true,
        rules = listOf(bleGlob("JCI-SE-*")),
    )

    private fun gentex() = Fleet(
        id = "fleet-gentex",
        name = "Gentex",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Gentex connected mirror. The Bluetooth name is HomeLink Mirror.",
        builtIn = true,
        rules = listOf(bleGlob("HomeLink Mirror")),
    )

    private fun monster() = Fleet(
        id = "fleet-monster",
        name = "Monster",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Monster speaker. The Bluetooth name is RR270 APP or SBA36G APP.",
        builtIn = true,
        rules = listOf(
            bleGlob("RR270 APP"),
            bleGlob("SBA36G APP"),
        ),
    )

    private fun tribit() = Fleet(
        id = "fleet-tribit",
        name = "Tribit",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Tribit speaker. The Bluetooth name is LE_Tribit StormBox Blast.",
        builtIn = true,
        rules = listOf(bleGlob("LE_Tribit StormBox Blast")),
    )

    private fun martinLogan() = Fleet(
        id = "fleet-martinlogan",
        name = "MartinLogan",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "MartinLogan subwoofer. The Bluetooth name contains Dynamo 1100X.",
        builtIn = true,
        rules = listOf(bleName("Dynamo 1100X")),
    )

    private fun segwayNinebot() = Fleet(
        id = "fleet-segway-ninebot",
        name = "Segway-Ninebot",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Segway-Ninebot scooter. The Bluetooth name starts with NBScooter.",
        builtIn = true,
        rules = listOf(bleGlob("NBScooter*")),
    )

    private fun pacificTrack() = Fleet(
        id = "fleet-pacific-track",
        name = "Pacific Track",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Pacific Track electronic logging device. The Bluetooth name is PT30_ plus four characters. The address is not the rule.",
        builtIn = true,
        rules = listOf(bleGlob("PT30_????")),
    )

    private fun marshall() = Fleet(
        id = "fleet-marshall",
        name = "Marshall",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Marshall speaker. The Bluetooth name is STANMORE II, ACTON II, STANMORE III [LE], or ACTON III [LE].",
        builtIn = true,
        rules = listOf(
            bleGlob("STANMORE II"),
            bleGlob("STANMORE III [LE]"),
            bleGlob("ACTON III [LE]"),
            bleGlob("ACTON II"),
        ),
    )

    private fun blueDriver() = Fleet(
        id = "fleet-bluedriver",
        name = "BlueDriver",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "BlueDriver OBD adapter. The Bluetooth name is BlueDriv.",
        builtIn = true,
        rules = listOf(bleGlob("BlueDriv")),
    )

    private fun oralB() = Fleet(
        id = "fleet-oral-b",
        name = "Oral-B",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Oral-B toothbrush. The Bluetooth name is Oral-B Toothbrush.",
        builtIn = true,
        rules = listOf(bleGlob("Oral-B Toothbrush")),
    )

    private fun furbo() = Fleet(
        id = "fleet-furbo",
        name = "Furbo",
        enabled = true,
        colorIndex = Hue.CAMERA,
        kind = SignatureClass.CAMERA,
        matchAny = true,
        notes = "Furbo pet camera. The Bluetooth name is Furbo3-S3.",
        builtIn = true,
        rules = listOf(bleGlob("Furbo3-S3")),
    )

    private fun mocreo() = Fleet(
        id = "fleet-mocreo",
        name = "MOCREO",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "MOCREO temperature or leak sensor. The Bluetooth name is MOCREO.",
        builtIn = true,
        rules = listOf(bleGlob("MOCREO")),
    )

    private fun huami() = Fleet(
        id = "fleet-huami",
        name = "Huami band or watch",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Huami band or watch, including a Mi Band, Amazfit, or Zepp. Huami's company id. Heart rate shows only when activity heart-rate broadcast is on.",
        builtIn = true,
        decode = CatalogDecodes.huami,
        rules = listOf(bleMfg(0x0157)),
    )

    private fun movesense() = Fleet(
        id = "fleet-movesense",
        name = "Movesense",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Movesense heart-rate or motion sensor. The Bluetooth name is Movesense plus a serial.",
        builtIn = true,
        rules = listOf(bleGlob("Movesense *")),
    )

    private fun windowsPc() = Fleet(
        id = "fleet-windows-pc",
        name = "Windows PC",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.PHONE,
        matchAny = true,
        notes = "Windows PC still using its factory name. That name is DESKTOP- or LAPTOP- plus random characters, on a Wi-Fi Direct group, a mobile hotspot, or Bluetooth.",
        builtIn = true,
        rules = listOf(
            wifiGlob("DIRECT-??DESKTOP-*"),
            wifiGlob("DIRECT-??LAPTOP-*"),
            wifiGlob("DESKTOP-??????? ????"),
            wifiGlob("LAPTOP-??????? ????"),
            wifiGlob("LAPTOP-???????? ????"),
            bleGlob("DESKTOP-???????"),
            bleGlob("LAPTOP-???????"),
            bleGlob("LAPTOP-????????"),
        ),
    )

    private fun switchBot() = Fleet(
        id = "fleet-switchbot",
        name = "SwitchBot",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "SwitchBot button, meter, curtain, or other home device. The company id is SwitchBot's. The type is in the scan response. A newer model can leave that type blank. Battery, temperature, and humidity follow the published meter broadcast. Carbon dioxide follows that broadcast on a meter that sends it. Temperature stays in degrees Celsius. A curtain, plug, or hub does not show a temperature.",
        builtIn = true,
        decode = CatalogDecodes.switchbot,
        rules = listOf(
            bleMfg(0x0969),
            bleUuid("FD3D"),
        ),
    )

    private fun shellyBlu() = Fleet(
        id = "fleet-shelly-blu",
        name = "Shelly BLU",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Shelly BLU sensor. The Bluetooth name is SBDW-002C, SBBT-002C, SBHT-003C, or SBMO-003Z. Readings on the shared sensor service stay on BTHome.",
        builtIn = true,
        rules = listOf(
            bleGlob("SBDW-002C"),
            bleGlob("SBBT-002C"),
            bleGlob("SBHT-003C"),
            bleGlob("SBMO-003Z"),
        ),
    )

    private fun hiLinkLd2410() = Fleet(
        id = "fleet-hilink-ld2410",
        name = "Hi-Link LD2410 radar",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Hi-Link LD2410 presence radar. The Bluetooth name starts with HLK-LD2410. The chip company id is shared, so this row uses the name.",
        builtIn = true,
        rules = listOf(bleGlob("HLK-LD2410*")),
    )

    private fun aranet() = Fleet(
        id = "fleet-aranet",
        name = "Aranet",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Aranet4 air sensor. The company id is Aranet's. The Bluetooth name is Aranet4 plus a serial. Readings show when the advertisement is the long form.",
        builtIn = true,
        decode = CatalogDecodes.aranet,
        rules = listOf(
            bleMfg(0x0702),
            bleUuid("FCE0"),
            bleGlob("Aranet4 *"),
        ),
    )

    private fun airthings() = Fleet(
        id = "fleet-airthings",
        name = "Airthings",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Airthings radon or air-quality monitor. The company id is Airthings'. The advertisement carries the serial only.",
        builtIn = true,
        decode = CatalogDecodes.airthings,
        rules = listOf(bleMfg(0x0334)),
    )

    private fun teltonikaEye() = Fleet(
        id = "fleet-teltonika-eye",
        name = "Teltonika EYE",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Teltonika EYE sensor or beacon. Manufacturer data that starts with the EYE marker is this row. The company id alone is not the rule. Routers stay on the Teltonika row.",
        builtIn = true,
        rules = listOf(bleMfgData(0x089A, "01")),
    )

    private fun allianceBt() = Fleet(
        id = "fleet-alliance-bt",
        name = "Alliance bt",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Alliance outdoor light or range extender on the default network. The Bluetooth name is Fulife. A secured network uses the installer's name, so that name is not this row.",
        builtIn = true,
        rules = listOf(bleGlob("Fulife")),
    )

    private fun qingping() = Fleet(
        id = "fleet-qingping",
        name = "Qingping",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Qingping thermometer, hygrometer, air monitor, clock, or door sensor. Service FDCD is Qingping's. Some models also send Xiaomi's service and show on both rows.",
        builtIn = true,
        rules = listOf(bleUuid("FDCD")),
    )

    private fun mikrotikTag() = Fleet(
        id = "fleet-mikrotik-tag",
        name = "MikroTik BLE tag",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "MikroTik TG-BT5 tag in MikroTik format. Manufacturer data that starts with 01 is this row. The company id alone is not the rule. Routers stay on the MikroTik row. Readings stay hidden when encryption is on.",
        builtIn = true,
        decode = CatalogDecodes.mikrotikTag,
        rules = listOf(bleMfgData(0x094F, "01")),
    )

    private fun hormann() = Fleet(
        id = "fleet-hormann",
        name = "Hörmann",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Hörmann garage door operator with BlueSecur. The service is Hörmann's. How far the door is open stays off this row.",
        builtIn = true,
        rules = listOf(bleUuid("669A9001-0008-968F-E311-6050405558B3")),
    )

    private fun sensirion() = Fleet(
        id = "fleet-sensirion",
        name = "Sensirion",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Sensirion CO2 or temperature and humidity gadget. The Bluetooth name is MyCO2, or SHT40, SHT41, or SHT45 Gadget. The company id is shared with other Sensirion boards, so the name is the rule.",
        builtIn = true,
        rules = listOf(
            bleGlob("MyCO2"),
            bleGlob("SHT4? Gadget"),
        ),
    )

    private fun tilt() = Fleet(
        id = "fleet-tilt",
        name = "Tilt hydrometer",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Tilt home-brew hydrometer. The iBeacon id is Tilt's. The generic iBeacon label stays off this radio.",
        builtIn = true,
        rules = listOf(bleMfgData(0x004C, "0215A495BB")),
    )

    private fun bleScale() = Fleet(
        id = "fleet-ble-scale",
        name = "BLE scale",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "Bathroom or body-composition scale that advertises the standard scale service. It is usually heard while someone is on it. The reading layout is not standard, so this row does not show a weight.",
        builtIn = true,
        rules = listOf(
            bleUuid("181D"),
            bleUuid("181B"),
        ),
    )

    private fun chefIq() = Fleet(
        id = "fleet-chefiq",
        name = "Chef iQ",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "CHEF iQ meat probe or iQ Sense base. The probe's Bluetooth name is CQ60. The company id is RJ Brands'. The probe advertises once it is off the charger. Battery shows on the older temperature packet.",
        builtIn = true,
        decode = CatalogDecodes.chefiq,
        rules = listOf(
            bleMfg(0x05CD),
            bleGlob("CQ60"),
        ),
    )

    private fun ela() = Fleet(
        id = "fleet-ela",
        name = "ELA Innovation",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "ELA Innovation Blue PUCK, COIN, or LITE tag in manufacturer-data mode. The company id is ELA's. A tag that sends only the standard temperature reading does not match. The name is a serial, so it is not the rule.",
        builtIn = true,
        decode = CatalogDecodes.ela,
        rules = listOf(bleMfg(0x0757)),
    )

    private fun pebble() = Fleet(
        id = "fleet-pebble",
        name = "Pebble",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "Pebble watch. It is heard while it is pairing or has no phone saved. A watch already paired to a phone sends an empty payload. The serial shows on the pairing advertisement.",
        builtIn = true,
        decode = CatalogDecodes.pebble,
        rules = listOf(
            bleMfg(0x0154),
            bleMfg(0x0EEA),
            bleUuid("FED9"),
        ),
    )

    private fun sesame() = Fleet(
        id = "fleet-sesame",
        name = "Sesame",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.LOCK,
        matchAny = true,
        notes = "Sesame lock, or a Sesame hub, sensor, or remote. The company id is CANDY HOUSE's. The service is Sesame's. It advertises so the app can find it.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x055A),
            bleUuid("FD81"),
        ),
    )

    private fun hubble() = Fleet(
        id = "fleet-hubble",
        name = "Hubble",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.BEACON,
        matchAny = true,
        notes = "Hubble Network tag or sensor. It advertises Hubble's service. The id inside the packet rotates, so this row does not show it. Version and sequence can show.",
        builtIn = true,
        decode = CatalogDecodes.hubble,
        rules = listOf(bleUuid("FCA6")),
    )

    private fun zwiftController() = Fleet(
        id = "fleet-zwift",
        name = "Zwift controller",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Zwift Play, Ride, or Click controller. It is heard while it is on and not connected to Zwift. The company id alone is not the rule. A trainer is not this row.",
        builtIn = true,
        decode = CatalogDecodes.zwift,
        rules = listOf(
            bleMfgData(0x094A, "02"),
            bleMfgData(0x094A, "03"),
            bleMfgData(0x094A, "07"),
            bleMfgData(0x094A, "08"),
            bleMfgData(0x094A, "09"),
        ),
    )

    private fun feniex() = Fleet(
        id = "fleet-feniex",
        name = "Feniex 4200",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Feniex 4200 light and siren controller. The Bluetooth name is Feniex 4200. That name is on while the controller is waiting for its app. A renamed controller does not match.",
        builtIn = true,
        rules = listOf(bleGlob("Feniex 4200")),
    )

    private fun vgate() = Fleet(
        id = "fleet-vgate",
        name = "Vgate iCar",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Vgate iCar Pro OBD adapter. The Bluetooth name is IOS-Vlink. It is on while the car powers the port. The Classic name is not this row.",
        builtIn = true,
        rules = listOf(bleGlob("IOS-Vlink")),
    )

    private fun canonPrinter() = Fleet(
        id = "fleet-canon-printer",
        name = "Canon printer",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Canon inkjet printer during wireless setup. The Wi-Fi name starts with Canon_ij_, or it is DIRECT- plus four characters plus -TR4700series or -G6000series. That network is temporary. A camera stays on the Canon row. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Canon_ij_*"),
            wifiGlob("DIRECT-????-TR4700series"),
            wifiGlob("DIRECT-????-G6000series"),
        ),
    )

    private fun specializedTurbo() = Fleet(
        id = "fleet-specialized-turbo",
        name = "Specialized Turbo",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Specialized Turbo bike computer. It matches an Apple beacon whose id starts with TURBOHMI, a Bluetooth name that starts with WSBC, or older bikes that put TURBOHMI in the Nordic manufacturer data. Pattern match, not that bike.",
        builtIn = true,
        rules = listOf(
            bleMfgData(0x004C, "0215545552424F484D49"),
            bleMfgData(0x0059, "545552424F484D49"),
            bleGlob("WSBC*"),
        ),
    )

    private fun bm6() = Fleet(
        id = "fleet-bm6",
        name = "BM6",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "BM6 battery monitor. It matches the beacon id. A unit advertised as Battery Guard uses the same id. Pattern match, not that vehicle.",
        builtIn = true,
        rules = listOf(bleMfgData(0x004C, "02153BA29CD9A42C894856BADAF2606EF777")),
    )

    private fun husqvarna() = Fleet(
        id = "fleet-husqvarna",
        name = "Husqvarna",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Husqvarna or Gardena Bluetooth gear, including a robotic mower. The company id is Husqvarna's. The scan service is also used by other Gardena Bluetooth devices.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0426),
            bleUuid("98bd0001-0b0e-421a-84e5-ddbf75dc6de4"),
        ),
    )

    private fun medcomInspector() = Fleet(
        id = "fleet-medcom-inspector",
        name = "Inspector BLE",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Medcom Inspector radiation meter. The Bluetooth name is InspectorBLE- plus four characters, or it advertises the Inspector service.",
        builtIn = true,
        rules = listOf(
            bleGlob("InspectorBLE-????"),
            bleUuid("39b31fec-b63a-4ef7-b163-a7317872007f"),
        ),
    )

    private fun improvWifi() = Fleet(
        id = "fleet-improv",
        name = "Improv Wi-Fi",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Improv Wi-Fi setup. The device advertises the Improv service while it is waiting for a network. The setup state shows.",
        builtIn = true,
        decode = CatalogDecodes.improv,
        rules = listOf(bleUuid("00467768-6228-2272-4663-277478268000")),
    )

    private fun eq3() = Fleet(
        id = "fleet-eq3",
        name = "eQ-3",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.THERMOSTAT,
        matchAny = true,
        notes = "eQ-3 radiator thermostat. The Bluetooth name starts with CC-RT-BLE or CC-RT-M-BLE.",
        builtIn = true,
        rules = listOf(
            bleGlob("CC-RT-BLE*"),
            bleGlob("CC-RT-M-BLE*"),
        ),
    )

    private fun pinecil() = Fleet(
        id = "fleet-pinecil",
        name = "Pinecil",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Pinecil soldering iron. The Bluetooth name starts with Pinecil-, or it advertises the Pinecil service.",
        builtIn = true,
        rules = listOf(
            bleGlob("Pinecil-*"),
            bleUuid("9eae1000-9d0d-48c5-AA55-33e27f9bc533"),
        ),
    )

    private fun eufyScale() = Fleet(
        id = "fleet-eufy-scale",
        name = "eufy Smart Scale",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "eufy smart scale. The Bluetooth name starts with eufy T91 and two more characters. That radio is not labeled as the eufy camera.",
        builtIn = true,
        rules = listOf(bleGlob("eufy T91??*")),
    )

    private fun playerData() = Fleet(
        id = "fleet-playerdata",
        name = "PlayerData",
        enabled = true,
        colorIndex = Hue.TRACKER,
        kind = SignatureClass.WEARABLE,
        matchAny = true,
        notes = "PlayerData tracker. Manufacturer data that starts with 0101 is this row. The company id alone is not the rule.",
        builtIn = true,
        rules = listOf(bleMfgData(0x09B8, "0101")),
    )

    private fun blinkCharging() = Fleet(
        id = "fleet-blink-charging",
        name = "Blink charger",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Blink EV charger. The Wi-Fi name starts with Blink-L1- or Blink-L2-. The camera row stays BLINK- plus four characters.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Blink-L1-*"),
            wifiGlob("Blink-L2-*"),
        ),
    )

    private fun rachio() = Fleet(
        id = "fleet-rachio",
        name = "Rachio",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Rachio sprinkler controller. The Wi-Fi name is Rachio- plus six characters.",
        builtIn = true,
        rules = listOf(wifiGlob("Rachio-??????")),
    )

    private fun pwrview() = Fleet(
        id = "fleet-pwrview",
        name = "PWRview",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Generac PWRview monitor. The Wi-Fi name is PWRview- plus five characters.",
        builtIn = true,
        rules = listOf(wifiGlob("PWRview-?????")),
    )

    private fun lgSc9s() = Fleet(
        id = "fleet-lg-sc9s",
        name = "LG SC9S",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "LG SC9S soundbar. The Bluetooth or Wi-Fi name starts with LG_Speaker_SC9S_. A renamed bar uses another name.",
        builtIn = true,
        rules = listOf(
            bleGlob("LG_Speaker_SC9S_*"),
            wifiGlob("LG_Speaker_SC9S_*"),
        ),
    )

    private fun flightWall() = Fleet(
        id = "fleet-flightwall",
        name = "FlightWall",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "FlightWall aircraft display. The Wi-Fi name is Flightwall- plus six characters while it is in setup.",
        builtIn = true,
        rules = listOf(wifiGlob("Flightwall-??????")),
    )

    private fun trane() = Fleet(
        id = "fleet-trane",
        name = "Trane",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Trane heating and air equipment. The Bluetooth name is TRANE_BLE_DEVICE.",
        builtIn = true,
        rules = listOf(bleGlob("TRANE_BLE_DEVICE")),
    )

    private fun narwal() = Fleet(
        id = "fleet-narwal",
        name = "Narwal",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Narwal robot vacuum. The Bluetooth name is NARWAL- plus six hex characters.",
        builtIn = true,
        rules = listOf(bleGlob("NARWAL-??????")),
    )

    private fun dashCam() = Fleet(
        id = "fleet-dash-cam",
        name = "Dash cam",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Dashcam Wi-Fi. The name is Dash- plus four digits. Bluetooth does not match. A renamed camera does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("Dash-????")),
    )

    private fun v100Dashcam() = Fleet(
        id = "fleet-v100-dashcam",
        name = "V100 dashcam",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Dashcam Wi-Fi. The name is V100_ plus eight characters. Vantop and E-YEEGER tell the phone to join that network. Bluetooth does not match. A renamed camera does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("V100_????????")),
    )

    private fun lime() = Fleet(
        id = "fleet-lime",
        name = "Lime",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Lime shared scooter or bike. The Bluetooth name is lime- plus twelve characters.",
        builtIn = true,
        rules = listOf(bleGlob("lime-????????????")),
    )

    private fun miofive() = Fleet(
        id = "fleet-miofive",
        name = "Miofive",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Miofive dashcam. The Bluetooth name starts with Miofive_S1_. The Wi-Fi name starts with Miofive_. A renamed camera does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("Miofive_S1_*"),
            wifiGlob("Miofive_*"),
        ),
    )

    private fun powerDrive() = Fleet(
        id = "fleet-powerdrive",
        name = "PowerDrive",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "PowerDrive Bluetooth power inverter. The Bluetooth name starts with POWERDRIVER- or is PowerDrive Plus.",
        builtIn = true,
        rules = listOf(
            bleGlob("POWERDRIVER-*"),
            bleGlob("PowerDrive Plus"),
        ),
    )

    private fun auraS4t() = Fleet(
        id = "fleet-aura-s4t",
        name = "Aura S4T Pro",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Ultimea Aura S4T Pro soundbar. The Bluetooth name is Aura S4T Pro BLE.",
        builtIn = true,
        rules = listOf(bleGlob("Aura S4T Pro BLE")),
    )

    private fun goPower() = Fleet(
        id = "fleet-go-power",
        name = "Go Power",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Go Power solar charge controller. The Bluetooth name is GP-RVC-30-MPPT.",
        builtIn = true,
        rules = listOf(bleGlob("GP-RVC-30-MPPT")),
    )

    private fun coolLed() = Fleet(
        id = "fleet-coolled",
        name = "CoolLED",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.SIGNAGE,
        matchAny = true,
        notes = "CoolLED display. The Bluetooth name is CoolLEDX or CoolLEDUX.",
        builtIn = true,
        rules = listOf(
            bleGlob("CoolLEDX"),
            bleGlob("CoolLEDUX"),
        ),
    )

    private fun raycon() = Fleet(
        id = "fleet-raycon",
        name = "Raycon",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Raycon earbuds. The Bluetooth name is Raycon Everyday Earbuds.",
        builtIn = true,
        rules = listOf(bleGlob("Raycon Everyday Earbuds")),
    )

    private fun sp110e() = Fleet(
        id = "fleet-sp110e",
        name = "SP110E",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "SP110E LED controller. The Bluetooth name is SP110E. A renamed controller does not match.",
        builtIn = true,
        rules = listOf(bleGlob("SP110E")),
    )

    private fun applePencil() = Fleet(
        id = "fleet-apple-pencil",
        name = "Apple Pencil",
        enabled = true,
        colorIndex = Hue.FIND_MY,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "Apple Pencil. The Bluetooth name is Apple Pencil.",
        builtIn = true,
        rules = listOf(bleGlob("Apple Pencil")),
    )

    private fun nanoleaf() = Fleet(
        id = "fleet-nanoleaf",
        name = "Nanoleaf",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Nanoleaf light. The company id is Nanoleaf's. A Wi-Fi name does not match.",
        builtIn = true,
        rules = listOf(bleMfg(0x080B)),
    )

    private fun hunterDouglas() = Fleet(
        id = "fleet-hunter-douglas",
        name = "Hunter Douglas",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Hunter Douglas window shade. The company id is Hunter Douglas's. A Wi-Fi name does not match.",
        builtIn = true,
        rules = listOf(bleMfg(0x0819)),
    )

    private fun nexar() = Fleet(
        id = "fleet-nexar",
        name = "Nexar",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Nexar dashcam. The Wi-Fi name starts with DIRECT-Nexar(5G)-. A name with a space before (5G) does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("DIRECT-Nexar(5G)-*")),
    )

    private fun thinkware() = Fleet(
        id = "fleet-thinkware",
        name = "Thinkware",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Thinkware dashcam. The Wi-Fi name starts with Thinkware_. Bluetooth does not match. A renamed camera does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("Thinkware_*")),
    )

    private fun sp548e() = Fleet(
        id = "fleet-sp548e",
        name = "SP548E",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "SP548E LED controller. The Bluetooth name is SP548E. The Wi-Fi name starts with SP548E_. A renamed controller does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("SP548E"),
            wifiGlob("SP548E_*"),
        ),
    )

    private fun speedCheck() = Fleet(
        id = "fleet-speedcheck",
        name = "SpeedCheck",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.SIGNAGE,
        matchAny = true,
        notes = "Carmanah SpeedCheck radar speed sign. The Bluetooth name starts with SpeedCheck- and six characters. A name with a space does not match. A Wi-Fi name does not match.",
        builtIn = true,
        rules = listOf(bleGlob("SpeedCheck-??????")),
    )

    private fun ecovacs() = Fleet(
        id = "fleet-ecovacs",
        name = "Ecovacs",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Ecovacs robot vacuum. The Wi-Fi name starts with ECOVACS_. A name with a hyphen does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("ECOVACS_*")),
    )

    private fun aquanta() = Fleet(
        id = "fleet-aquanta",
        name = "Aquanta",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Aquanta water-heater controller. The Wi-Fi name starts with Aquanta-. A name with a space does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("Aquanta-*")),
    )

    private fun ringChime() = Fleet(
        id = "fleet-ring-chime",
        name = "Ring Chime",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Ring Chime. The Wi-Fi name starts with Chime-. The setup guide labels that network Chime- and five characters. A longer suffix still matches. A name with a space does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("Chime-*")),
    )

    private fun ekg() = Fleet(
        id = "fleet-ekg",
        name = "EKG",
        enabled = true,
        colorIndex = Hue.HEALTH,
        kind = SignatureClass.HEALTH,
        matchAny = true,
        notes = "EKG. The Bluetooth name starts with EKG- and three pairs of hex. A name with a space does not match. A Wi-Fi name does not match.",
        builtIn = true,
        rules = listOf(bleGlob("EKG-??-??-??")),
    )

    private fun botslab() = Fleet(
        id = "fleet-botslab",
        name = "Botslab",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Botslab dashcam. The Bluetooth or Wi-Fi name is Botslab-G980HMC- plus four characters. A renamed camera does not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Botslab-G980HMC-????"),
            bleGlob("Botslab-G980HMC-????"),
        ),
    )

    private fun glocalMe() = Fleet(
        id = "fleet-glocalme",
        name = "GlocalMe",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "GlocalMe portable hotspot. The Wi-Fi name starts with GlocalMe_. A name with a space does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("GlocalMe_*")),
    )

    private fun ancel() = Fleet(
        id = "fleet-ancel",
        name = "ANCEL",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "ANCEL OBD adapter. Bluetooth and Wi-Fi names start with OBD_ANCEL. A name that is only ANCEL does not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("OBD_ANCEL*"),
            bleGlob("OBD_ANCEL*"),
        ),
    )

    private fun bond() = Fleet(
        id = "fleet-bond",
        name = "Bond",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Bond bridge or Smart by Bond fan. The Wi-Fi name starts with Bond Config followed by a space. A name without the space does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("Bond Config *")),
    )

    private fun smartBox() = Fleet(
        id = "fleet-smartbox",
        name = "SmartBox",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "HIEHA SmartBox Android Auto adapter. The Bluetooth or Wi-Fi name is SmartBox- plus four characters. A longer or shorter suffix does not match. A name without the hyphen does not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("SmartBox-????"),
            bleGlob("SmartBox-????"),
        ),
    )

    private fun earFun() = Fleet(
        id = "fleet-earfun",
        name = "EarFun",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "EarFun headphones. The Bluetooth name is EarFun Wave Pro. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("EarFun Wave Pro")),
    )

    private fun jabra() = Fleet(
        id = "fleet-jabra",
        name = "Jabra",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Jabra headset. The Bluetooth name is Jabra Evolve2 65 or Jabra Evolve2 85. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(
            bleGlob("Jabra Evolve2 65"),
            bleGlob("Jabra Evolve2 85"),
        ),
    )

    private fun soundpeats() = Fleet(
        id = "fleet-soundpeats",
        name = "SOUNDPEATS",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "SOUNDPEATS earbuds. The Bluetooth name is SOUNDPEATS Air5 Pro+. A name without the plus does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("SOUNDPEATS Air5 Pro+")),
    )

    private fun twinkly() = Fleet(
        id = "fleet-twinkly",
        name = "Twinkly",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Twinkly lights. The Wi-Fi name is Twinkly_ plus six characters. A shorter or longer suffix does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("Twinkly_??????")),
    )

    private fun fellowAiden() = Fleet(
        id = "fleet-fellow",
        name = "Fellow Aiden",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Fellow Aiden coffee brewer. The Bluetooth name is Fellow Aiden plus a space and four characters. A name without the space does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("Fellow Aiden ????")),
    )

    private fun onnEarbuds() = Fleet(
        id = "fleet-onn",
        name = "onn.",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "onn. earbuds. The Bluetooth name is onn. TWS Open-Ear Pro. A different onn. name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("onn. TWS Open-Ear Pro")),
    )

    private fun havit() = Fleet(
        id = "fleet-havit",
        name = "HAVIT",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "HAVIT headphones. The Bluetooth name is HAVIT SPACE S1. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("HAVIT SPACE S1")),
    )

    private fun cmfBuds() = Fleet(
        id = "fleet-cmf",
        name = "CMF",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "CMF earbuds. The Bluetooth name is CMF Buds Pro 2. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("CMF Buds Pro 2")),
    )

    private fun rt270() = Fleet(
        id = "fleet-rt270",
        name = "RT270",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Cognosos vehicle-inventory tag. The Bluetooth name is RT270. A different name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("RT270")),
    )

    private fun shellyPlus() = Fleet(
        id = "fleet-shelly-plus",
        name = "Shelly Plus 1",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Shelly Plus 1 relay. The Wi-Fi name is ShellyPlus1- plus twelve characters. A shorter or longer suffix does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("ShellyPlus1-????????????")),
    )

    private fun ddpai() = Fleet(
        id = "fleet-ddpai",
        name = "DDPAI",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "DDPAI dashcam. The Wi-Fi name is DDPAI_N3Pro_ plus four characters. A spaced name does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("DDPAI_N3Pro_????")),
    )

    private fun sumpAlarm() = Fleet(
        id = "fleet-sump-alarm",
        name = "Sump Alarm",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Sump Alarm pump alarm. The Wi-Fi name is SumpAlarm plus four characters. A spaced name does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("SumpAlarm????")),
    )

    private fun heavys() = Fleet(
        id = "fleet-heavys",
        name = "Heavys",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Heavys earbuds. The Bluetooth name is Heavys Earbuds. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("Heavys Earbuds")),
    )

    private fun seaConnect() = Fleet(
        id = "fleet-seaconnect",
        name = "SeaConnect 370",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Sealevel SeaConnect 370 gateway. The Wi-Fi name is SL370-21 plus four characters. A shorter or longer suffix does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("SL370-21????")),
    )

    private fun cync() = Fleet(
        id = "fleet-cync",
        name = "Cync",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Cync light. The Bluetooth name is Cync- plus three characters. A shorter or longer suffix does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("Cync-???")),
    )

    private fun easyStart() = Fleet(
        id = "fleet-easystart",
        name = "EasyStart",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Micro-Air EasyStart soft starter. The Bluetooth name is EasyStart_ plus four characters. A shorter or longer suffix does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("EasyStart_????")),
    )

    private fun hpTuners() = Fleet(
        id = "fleet-hptuners",
        name = "HP Tuners",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "HP Tuners MPVI3 vehicle interface. The Bluetooth name is HP Tuners MPVI3. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("HP Tuners MPVI3")),
    )

    private fun siteSage() = Fleet(
        id = "fleet-sitesage",
        name = "SiteSage",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "SiteSage gateway. The Wi-Fi name starts with SiteSage2_0. A different name does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("SiteSage2_0*")),
    )

    private fun taramps() = Fleet(
        id = "fleet-taramps",
        name = "TARAMPS",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "Taramps audio processor. The Bluetooth name is TARAMPS PRO. A longer name does not match. A renamed processor does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("TARAMPS PRO")),
    )

    private fun ufi() = Fleet(
        id = "fleet-ufi",
        name = "uFi",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.OTHER,
        matchAny = true,
        notes = "uFi portable hotspot. The Wi-Fi name is uFi_ plus six characters. A shorter or longer suffix does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("uFi_??????")),
    )

    private fun vm207() = Fleet(
        id = "fleet-vm207",
        name = "VM-207",
        enabled = true,
        colorIndex = Hue.AUDIO,
        kind = SignatureClass.AUDIO,
        matchAny = true,
        notes = "VM-207 Bluetooth FM transmitter. The Bluetooth name is VM-207-BLE. A different name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("VM-207-BLE")),
    )

    private fun shelly1PmMini() = Fleet(
        id = "fleet-shelly-1pm-mini",
        name = "Shelly 1PM Mini Gen4",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "Shelly 1PM Mini Gen4 relay. The name is Shelly1PMMiniG4- plus twelve characters on Wi-Fi and on Bluetooth. A shorter or longer suffix does not match. A different Shelly name does not match.",
        builtIn = true,
        rules = listOf(
            wifiGlob("Shelly1PMMiniG4-????????????"),
            bleGlob("Shelly1PMMiniG4-????????????"),
        ),
    )

    private fun wiz() = Fleet(
        id = "fleet-wiz",
        name = "WiZ",
        enabled = true,
        colorIndex = Hue.HOME_CAM,
        kind = SignatureClass.HOME,
        matchAny = true,
        notes = "WiZ light. The Wi-Fi name is WiZConfig_ plus four characters. A shorter or longer suffix does not match. Bluetooth does not match.",
        builtIn = true,
        rules = listOf(wifiGlob("WiZConfig_????")),
    )

    private fun sram() = Fleet(
        id = "fleet-sram",
        name = "SRAM",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "SRAM bike part. It matches SRAM's company id, SRAM's service, or a Bluetooth name that is SRAM plus ten characters. A shorter or longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(
            bleMfg(0x0933),
            bleUuid("FE51"),
            bleGlob("SRAM ??????????"),
        ),
    )

    private fun powerStep() = Fleet(
        id = "fleet-powerstep",
        name = "PowerStep",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "AMP Research PowerStep running board. The Bluetooth name is PowerStep- plus six characters. A shorter or longer suffix does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("PowerStep-??????")),
    )

    private fun carBack() = Fleet(
        id = "fleet-carback",
        name = "Trek CarBack",
        enabled = true,
        colorIndex = Hue.VEHICLE,
        kind = SignatureClass.VEHICLE,
        matchAny = true,
        notes = "Trek CarBack bike radar. The Bluetooth name is CarBack. A longer name does not match. Wi-Fi does not match.",
        builtIn = true,
        rules = listOf(bleGlob("CarBack")),
    )

    private fun oui(prefix: String) = MatchRule(RuleKind.OUI, text = prefix)
    private fun vendorIe(prefix: String) = MatchRule(RuleKind.VENDOR_IE_OUI, text = prefix)
    private fun name(text: String) = MatchRule(RuleKind.NAME_CONTAINS, text = text)
    private fun glob(pattern: String) = MatchRule(RuleKind.NAME_GLOB, text = pattern)
    private fun bleName(text: String) =
        MatchRule(RuleKind.NAME_CONTAINS, text = text, radio = RadioKind.BLE)
    private fun bleGlob(pattern: String) =
        MatchRule(RuleKind.NAME_GLOB, text = pattern, radio = RadioKind.BLE)
    private fun svcData(uuid: String, prefix: String) =
        MatchRule(RuleKind.SERVICE_DATA, text = uuid, dataPrefixHex = prefix, radio = RadioKind.BLE)
    /** Service data for [uuid] with any payload (DULT FCB2). */
    private fun svcAny(uuid: String) =
        MatchRule(RuleKind.SERVICE_DATA, text = uuid, dataPrefixHex = "", radio = RadioKind.BLE)
    private fun svcContainsAscii(text: String) = MatchRule(
        RuleKind.SERVICE_DATA,
        text = "",
        dataPrefixHex = text.encodeToByteArray().joinToString("") { "%02X".format(it) },
        radio = RadioKind.BLE,
    )
    private fun wifiName(text: String) =
        MatchRule(RuleKind.NAME_CONTAINS, text = text, radio = RadioKind.WIFI)
    private fun wifiGlob(pattern: String) =
        MatchRule(RuleKind.NAME_GLOB, text = pattern, radio = RadioKind.WIFI)
    private fun wifiOui(prefix: String) =
        MatchRule(RuleKind.OUI, text = prefix, radio = RadioKind.WIFI)
    private fun withWifiOuis(base: List<MatchRule>, ouis: List<String>) =
        base + ouis.map { wifiOui(it) }
    private fun uuid(short: String) = MatchRule(RuleKind.SERVICE_UUID, text = short)
    private fun bleUuid(short: String) =
        MatchRule(RuleKind.SERVICE_UUID, text = short, radio = RadioKind.BLE)
    private fun bleAppearance(code: String) =
        MatchRule(RuleKind.APPEARANCE, text = code, radio = RadioKind.BLE)
    private fun mfg(id: Int) = MatchRule(RuleKind.MANUFACTURER_ID, companyId = id)
    private fun bleMfg(id: Int) =
        MatchRule(RuleKind.MANUFACTURER_ID, companyId = id, radio = RadioKind.BLE)
    private fun mfgData(id: Int, prefix: String) =
        MatchRule(RuleKind.MANUFACTURER_DATA, companyId = id, dataPrefixHex = prefix)
    private fun bleMfgData(id: Int, prefix: String) =
        MatchRule(RuleKind.MANUFACTURER_DATA, companyId = id, dataPrefixHex = prefix, radio = RadioKind.BLE)

    fun newBlankFleet(): Fleet = Fleet(
        id = UUID.randomUUID().toString(),
        name = "New Signature",
        enabled = true,
        matchAny = true,
        colorIndex = 0,
        kind = SignatureClass.OTHER,
        rules = emptyList(),
    )
}
