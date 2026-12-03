#include "../main.h"
#include "../game/game.h"
#include "netgame.h"
#include "../gui/gui.h"
#include "../audiostream.h"

// voice
#include "../voice_new/MicroIcon.h"
#include "../voice_new/SpeakerList.h"
#include "../voice_new/Network.h"
#include "java/jniutil.h"

#include <string>
#include <vector>

//#define AUTH_BS "39FB2DEEDB49ACFB8D4EECE6953D2507988CCCF4410"//main
#define AUTH_BS "E02262CF28BC542486C558D4BE9EFB716592AFAF8B"
//#define AUTH_BS "3952314F524834355456464955525858554F3353"

extern UI* pUI;
extern CGame* pGame;
extern CAudioStream* pAudioStream;

int iNetModeNormalOnFootSendRate = 30;
int iNetModeNormalInCarSendRate = 30;
int iNetModeFiringSendRate = 30;
int iNetModeSendMultiplier = 2;

void RegisterRPCs(RakClientInterface *pRakClient);
void UnregisterRPCs(RakClientInterface *pRakClient);
void RegisterScriptRPCs(RakClientInterface *pRakClient);
void UnregisterScriptRPCs(RakClientInterface *pRakClient);

void InstallVehicleEngineLightPatches();

unsigned char GetPacketID(Packet *p)
{
    if (p == 0) return 255;

    if ((unsigned char)p->data[0] == ID_TIMESTAMP)
        return (unsigned char)p->data[sizeof(unsigned char) + sizeof(unsigned long)];
    else
        return (unsigned char)p->data[0];
}

extern CJavaWrapper *pJavaWrapper;

bool g_bShowroomUiActive = false;

static bool ReadCustomSmallString(RakNet::BitStream& bs, char* out, size_t outSize)
{
    if (!out || outSize == 0) return false;

    uint8_t len = 0;
    if (!bs.Read(len))
    {
        out[0] = '\0';
        return false;
    }

    const size_t writeLen = (len < outSize - 1) ? (size_t)len : (outSize - 1);

    for (size_t i = 0; i < writeLen; ++i)
    {
        uint8_t ch = 0;
        if (!bs.Read(ch))
        {
            out[0] = '\0';
            return false;
        }
        out[i] = (char)ch;
    }

    out[writeLen] = '\0';

    for (size_t i = writeLen; i < (size_t)len; ++i)
    {
        uint8_t dummy = 0;
        if (!bs.Read(dummy))
            break;
    }

    return true;
}

static bool ReadSizedStringSafe(RakNet::BitStream& bs, char** out, uint32_t maxLen)
{
    if (!out)
        return false;

    *out = nullptr;

    uint32_t len = 0;
    if (!bs.Read(len))
        return false;

    if (len > maxLen)
        return false;

    char* buffer = new char[len + 1];
    for (uint32_t i = 0; i < len; ++i)
    {
        if (!bs.Read(buffer[i]))
        {
            delete[] buffer;
            return false;
        }
    }

    buffer[len] = '\0';
    *out = buffer;
    return true;
}


static bool IsKnownSpawnId(int32_t spawnId)
{
    return spawnId >= 0 && spawnId <= 4;
}


static std::string ReadDeathSizedString(RakNet::BitStream& bs)
{
    uint8_t len = 0;
    if (!bs.Read(len) || !len)
        return std::string();

    std::string out;
    out.resize(len);
    for (uint8_t i = 0; i < len; ++i)
    {
        uint8_t ch = 0;
        if (!bs.Read(ch))
        {
            out.resize(i);
            break;
        }
        out[(size_t)i] = (char)ch;
    }
    return out;
}


static bool ReadBoolByteSafe(RakNet::BitStream& bs, bool& out)
{
    uint8_t value = 0;
    if (!bs.Read(value))
        return false;
    out = (value != 0);
    return true;
}

static bool ReadBattlePassJsonPayload(RakNet::BitStream& bs, std::string& outJson)
{
    outJson.clear();

    {
        RakNet::BitStream s32(bs);
        uint32_t len = 0;
        if (s32.Read(len) && len > 0 && len <= 65535)
        {
            std::string tmp;
            tmp.resize(len);
            bool ok = true;
            for (uint32_t i = 0; i < len; ++i)
            {
                char ch = 0;
                if (!s32.Read(ch)) { ok = false; break; }
                tmp[(size_t)i] = ch;
            }
            if (ok) { outJson = tmp; return true; }
        }
    }

    {
        RakNet::BitStream s16(bs);
        uint16_t len = 0;
        if (s16.Read(len) && len > 0 && len <= 8192)
        {
            std::string tmp;
            tmp.resize(len);
            bool ok = true;
            for (uint16_t i = 0; i < len; ++i)
            {
                char ch = 0;
                if (!s16.Read(ch)) { ok = false; break; }
                tmp[(size_t)i] = ch;
            }
            if (ok) { outJson = tmp; return true; }
        }
    }

    {
        RakNet::BitStream s8(bs);
        char buffer[4096];
        if (ReadCustomSmallString(s8, buffer, sizeof(buffer)) && buffer[0] != '\0')
        {
            outJson = buffer;
            return true;
        }
    }

    return false;
}

static std::string BuildDefaultBattlePassJson()
{
    return "{"
           "\"screen\":\"main\","
           "\"season_name\":\"BATTLE PASS\","
           "\"end_date\":\"2026-12-31\","
           "\"level\":7,"
           "\"exp\":340,"
           "\"exp_max\":500,"
           "\"bonus_exp\":50,"
           "\"bonus_cooldown\":\"02:15:00\","
           "\"premium_owned\":0,"
           "\"collect_all_count\":2,"
           "\"buy_level_price\":149,"
           "\"rewards\":["
           "{\"level\":1,\"free_title\":\"$10 000\",\"premium_title\":\"Premium Case\",\"free_state\":2,\"premium_state\":0},"
           "{\"level\":2,\"free_title\":\"5 EXP BOOST\",\"premium_title\":\"BMW M4\",\"free_state\":2,\"premium_state\":0},"
           "{\"level\":3,\"free_title\":\"Skin Pack\",\"premium_title\":\"Deluxe Coins\",\"free_state\":1,\"premium_state\":0},"
           "{\"level\":4,\"free_title\":\"Key x2\",\"premium_title\":\"Rare Case\",\"free_state\":0,\"premium_state\":0}"
           "],"
           "\"tasks\":["
           "{\"caption\":\"Mission\",\"description\":\"Complete the mission\",\"progress\":12,\"goal\":30,\"exp\":100,\"money\":5000,\"opened\":0,\"available\":1,\"state_text\":\"IN PROGRESS\"},"
           "{\"caption\":\"Mission\",\"description\":\"Complete the mission\",\"progress\":1,\"goal\":3,\"exp\":150,\"money\":10000,\"opened\":0,\"available\":1,\"state_text\":\"IN PROGRESS\"}"
           "],"
           "\"buy\":{"
           "\"premium_price_text\":\"399 RC\","
           "\"deluxe_price_text\":\"699 RC\","
           "\"premium_items\":[\"Case\",\"Coins\",\"Boost\",\"XP\"],"
           "\"deluxe_items\":[\"Case\",\"Coins\",\"Boost\",\"XP\",\"Vehicle\"],"
           "\"extra_rewards\":[\"Case\",\"Coins\",\"Boost\"]"
           "}"
           "}";
}

static void BuildDefaultSpawnSelection(std::vector<int>& spawnIds, std::vector<std::string>& titles, std::vector<bool>& availability, std::vector<std::string>& reasons)
{
    spawnIds.clear();
    titles.clear();
    availability.clear();
    reasons.clear();

    spawnIds.push_back(0);
    titles.emplace_back("VOKZAL");
    availability.push_back(true);
    reasons.emplace_back("Text");

    spawnIds.push_back(1);
    titles.emplace_back("DOM");
    availability.push_back(true);
    reasons.emplace_back("Text");

    spawnIds.push_back(2);
    titles.emplace_back("FRAKTsIYa");
    availability.push_back(true);
    reasons.emplace_back("Text");

    spawnIds.push_back(3);
    titles.emplace_back("SEMYa");
    availability.push_back(true);
    reasons.emplace_back("Text");

    spawnIds.push_back(4);
    titles.emplace_back("POSLEDNEE MESTO");
    availability.push_back(true);
    reasons.emplace_back("Text");
}

static bool TryReadSpawnSelectionPayloadStrict(RakNet::BitStream& bs, int32_t& selectedSpawnId, std::vector<int>& spawnIds, std::vector<std::string>& titles, std::vector<bool>& availability, std::vector<std::string>& reasons)
{
    selectedSpawnId = -1;

    uint16_t count = 0;
    if (!bs.Read(selectedSpawnId) || !bs.Read(count))
        return false;

    if (count > 128)
    {
        Log("SpawnSelection: invalid count=%u", (unsigned)count);
        return false;
    }

    spawnIds.clear();
    titles.clear();
    availability.clear();
    reasons.clear();
    spawnIds.reserve(count);
    titles.reserve(count);
    availability.reserve(count);
    reasons.reserve(count);

    for (uint16_t i = 0; i < count; ++i)
    {
        int32_t spawnId = 0;
        char title[128];
        char reason[160];
        bool available = true;
        title[0] = '0';
        reason[0] = '0';

        if (!bs.Read(spawnId))
            return false;

        if (!ReadCustomSmallString(bs, title, sizeof(title)))
            return false;

        if (!ReadBoolByteSafe(bs, available))
            return false;

        if (!ReadCustomSmallString(bs, reason, sizeof(reason)))
            return false;

        spawnIds.push_back((int)spawnId);
        titles.emplace_back(title);
        availability.push_back(available);
        reasons.emplace_back(reason);
    }

    return true;
}

static bool TryReadSpawnSelectionPayloadCountFirst(RakNet::BitStream& bs, int32_t& selectedSpawnId, std::vector<int>& spawnIds, std::vector<std::string>& titles, std::vector<bool>& availability, std::vector<std::string>& reasons)
{
    selectedSpawnId = -1;

    uint16_t count = 0;
    if (!bs.Read(count))
        return false;

    if (count == 0 || count > 128)
        return false;

    spawnIds.clear();
    titles.clear();
    availability.clear();
    reasons.clear();
    spawnIds.reserve(count);
    titles.reserve(count);
    availability.reserve(count);
    reasons.reserve(count);

    for (uint16_t i = 0; i < count; ++i)
    {
        int32_t spawnId = 0;
        char title[128];
        char reason[160];
        bool available = true;
        title[0] = '0';
        reason[0] = '0';

        if (!bs.Read(spawnId))
            return false;

        if (!ReadCustomSmallString(bs, title, sizeof(title)))
            return false;

        if (!ReadBoolByteSafe(bs, available))
            return false;

        if (!ReadCustomSmallString(bs, reason, sizeof(reason)))
            return false;

        spawnIds.push_back((int)spawnId);
        titles.emplace_back(title);
        availability.push_back(available);
        reasons.emplace_back(reason);
    }

    if (!spawnIds.empty())
        selectedSpawnId = spawnIds[0];

    return true;
}

static bool TryReadSpawnSelectionPayloadIdsOnly(RakNet::BitStream& bs, int32_t& selectedSpawnId, std::vector<int>& spawnIds, std::vector<std::string>& titles, std::vector<bool>& availability, std::vector<std::string>& reasons)
{
    selectedSpawnId = -1;

    uint16_t count = 0;
    if (!bs.Read(count))
        return false;

    if (count == 0 || count > 128)
        return false;

    spawnIds.clear();
    titles.clear();
    availability.clear();
    reasons.clear();
    spawnIds.reserve(count);
    titles.reserve(count);
    availability.reserve(count);
    reasons.reserve(count);

    for (uint16_t i = 0; i < count; ++i)
    {
        int32_t spawnId = 0;
        if (!bs.Read(spawnId))
            return false;

        if (!IsKnownSpawnId(spawnId))
            return false;

        spawnIds.push_back((int)spawnId);
        availability.push_back(true);

        switch (spawnId)
        {
            case 0: titles.emplace_back("VOKZAL"); reasons.emplace_back("Text"); break;
            case 1: titles.emplace_back("DOM"); reasons.emplace_back("Text"); break;
            case 2: titles.emplace_back("FRAKTsIYa"); reasons.emplace_back("Text"); break;
            case 3: titles.emplace_back("SEMYa"); reasons.emplace_back("Text"); break;
            case 4: titles.emplace_back("POSLEDNEE MESTO"); reasons.emplace_back("Text"); break;
            default: titles.emplace_back("TOChKA VYKhODA"); reasons.emplace_back("Text"); break;
        }
    }

    if (!spawnIds.empty())
        selectedSpawnId = spawnIds[0];

    return true;
}

static bool ReadSpawnSelectionPayload(RakNet::BitStream& bs, int32_t& selectedSpawnId, std::vector<int>& spawnIds, std::vector<std::string>& titles, std::vector<bool>& availability, std::vector<std::string>& reasons)
{
    RakNet::BitStream strict(bs);
    if (TryReadSpawnSelectionPayloadStrict(strict, selectedSpawnId, spawnIds, titles, availability, reasons))
        return true;

    RakNet::BitStream countFirst(bs);
    if (TryReadSpawnSelectionPayloadCountFirst(countFirst, selectedSpawnId, spawnIds, titles, availability, reasons))
        return true;

    RakNet::BitStream idsOnly(bs);
    if (TryReadSpawnSelectionPayloadIdsOnly(idsOnly, selectedSpawnId, spawnIds, titles, availability, reasons))
        return true;

    BuildDefaultSpawnSelection(spawnIds, titles, availability, reasons);
    selectedSpawnId = !spawnIds.empty() ? spawnIds[0] : -1;
    Log("SpawnSelection: fallback to built-in default list");
    return true;
}

CNetGame::CNetGame(const char* szHostOrIp, int iPort, const char *szPlayerName, const char* szPass)
{
    FLog("CNetGame initializing..");

    Network::OnRaknetConnect(szHostOrIp, iPort);

    m_pNetSet = new NET_SETTINGS;
    memset(m_szHostName, 0, 256);
    memset(m_szHostOrIp, 0, 256);

    strcpy(m_szHostName, "SA-MP");
    strncpy(m_szHostOrIp, szHostOrIp, sizeof(m_szHostOrIp));
    m_iPort = iPort;

    m_pRakClient = RakNetworkFactory::GetRakClientInterface();
    InitializePools();

    GetPlayerPool()->SetLocalPlayerName(szPlayerName);

    RegisterRPCs(m_pRakClient);
    RegisterScriptRPCs(m_pRakClient);
    m_pRakClient->SetPassword(szPass);

    memset(m_dwMapIcon, 0, sizeof(m_dwMapIcon));

    pGame->EnableClock(false);
    pGame->EnableZoneNames(false);

    m_pNetSet->iDeathDropMoney = 0;
    m_pNetSet->iSpawnsAvailable = 0;
    m_pNetSet->bNameTagLOS = 0;
    m_pNetSet->byteHoldTime = true;
    m_pNetSet->bUseCJWalk = 0;
    m_pNetSet->bDisableInteriorEnterExits = 0;
    m_pNetSet->bZoneNames = false;
    m_pNetSet->bInstagib = false;
    m_pNetSet->fNameTagDrawDistance = 70.0f;
    m_pNetSet->bFriendlyFire = true;
    m_pNetSet->byteWorldTime_Hour = 12;
    m_pNetSet->byteWorldTime_Minute = 0;
    m_pNetSet->byteWeather = 1;
    m_pNetSet->fGravity = 0.008f;
    m_bNameTagStatus = true;

    m_dwLastConnectAttempt = GetTickCount();
    SetGameState(GAMESTATE_WAIT_CONNECT);
    m_bLanMode = false;

    pJavaWrapper->HideLoadingScreen();
}

CNetGame::~CNetGame()
{
    m_pRakClient->Disconnect(0);
    UnregisterRPCs(m_pRakClient);
    UnregisterScriptRPCs(m_pRakClient);
    RakNetworkFactory::DestroyRakClientInterface(m_pRakClient);

    UninitializePools();

    if (m_pNetSet) {
        delete m_pNetSet;
        m_pNetSet = nullptr;
    }
}

void CNetGame::InitializePools()
{
    m_pPools = new NET_POOLS;
    m_pPools->pPlayerPool = new CPlayerPool();
    m_pPools->pVehiclePool = new CVehiclePool();
    m_pPools->pGangZonePool = new CGangZonePool();
    m_pPools->pPickupPool = new CPickupPool();
    m_pPools->pObjectPool = new CObjectPool();
    m_pPools->pTextLabelPool = new C3DTextLabelPool();
    m_pPools->pTextDrawPool = new CTextDrawPool();
    m_pPools->pActorPool = new CActorPool();
    m_pPools->pMenuPool = new CMenuPool();
    m_pPools->pPlayerBubblePool = new CPlayerBubblePool();
}

void CNetGame::UninitializePools()
{
    if (m_pPools->pPlayerPool) {
        delete m_pPools->pPlayerPool;
        m_pPools->pPlayerPool = nullptr;
    }

    if (m_pPools->pVehiclePool) {
        delete m_pPools->pVehiclePool;
        m_pPools->pVehiclePool = nullptr;
    }

    if (m_pPools->pGangZonePool) {
        delete m_pPools->pGangZonePool;
        m_pPools->pGangZonePool = nullptr;
    }

    if (m_pPools->pPickupPool) {
        delete m_pPools->pPickupPool;
        m_pPools->pPickupPool = nullptr;
    }

    if (m_pPools->pObjectPool) {
        delete m_pPools->pObjectPool;
        m_pPools->pObjectPool = nullptr;
    }

    if (m_pPools->pTextLabelPool) {
        delete m_pPools->pTextLabelPool;
        m_pPools->pTextLabelPool = nullptr;
    }

    if (m_pPools->pTextDrawPool) {
        delete m_pPools->pTextDrawPool;
        m_pPools->pTextDrawPool = nullptr;
    }

    if (m_pPools->pActorPool) {
        delete m_pPools->pActorPool;
        m_pPools->pActorPool = nullptr;
    }

    if (m_pPools->pMenuPool) {
        delete m_pPools->pMenuPool;
        m_pPools->pMenuPool = nullptr;
    }

    if (m_pPools->pPlayerBubblePool)
    {
        delete m_pPools->pPlayerBubblePool;
        m_pPools->pPlayerBubblePool = nullptr;
    }

    if (m_pPools) {
        delete m_pPools;
        m_pPools = nullptr;
    }

    if (m_pNetSet) {
        delete m_pNetSet;
        m_pNetSet = nullptr;
    }
}

void CNetGame::Process()
{
    static uint32_t time = GetTickCount();
    bool bProcess = false;
    if (GetTickCount() - time >= 1000 / 30)
    {
        UpdateNetwork();
        time = GetTickCount();
        bProcess = true;
    }
    if (m_pNetSet->byteHoldTime) {
        pGame->SetWorldTime(m_pNetSet->byteWorldTime_Hour, m_pNetSet->byteWorldTime_Minute);
    }

    if (GetGameState() == GAMESTATE_CONNECTED) {
        ProcessPools();
    }
    else {
        ProcessLoadingScreen();
    }

    if (GetGameState() == GAMESTATE_WAIT_CONNECT) {
        ProcessConnecting();
    }
}

void CNetGame::UpdateNetwork()
{
    bool breakStatus = false;
    Packet *pkt = nullptr;
    unsigned char packetIdentifier;

    while (pkt = m_pRakClient->Receive())
    {
        packetIdentifier = GetPacketID(pkt);

        switch (packetIdentifier) {
            case ID_AUTH_KEY:
                Packet_AuthKey(pkt);
                break;

            case ID_CONNECTION_ATTEMPT_FAILED:
                Packet_ConnectAttemptFailed(pkt);
                break;

            case ID_NO_FREE_INCOMING_CONNECTIONS:
                Packet_NoFreeIncomingConnections(pkt);
                break;

            case ID_DISCONNECTION_NOTIFICATION:
                Packet_DisconnectionNotification(pkt);
                break;

            case ID_CONNECTION_LOST:
                Packet_ConnectionLost(pkt);
                break;

            case ID_CONNECTION_REQUEST_ACCEPTED:
                Packet_ConnectionSucceeded(pkt);
                break;

            case ID_FAILED_INITIALIZE_ENCRIPTION:
                Packet_FailedInitializeEncription(pkt);
                break;

            case ID_CONNECTION_BANNED:
                Packet_ConnectionBanned(pkt);
                SetGameState(GAMESTATE_WAIT_CONNECT);
                break;

            case ID_INVALID_PASSWORD:
                Packet_InvalidPassword(pkt);
                break;

            case ID_VEHICLE_SYNC:
                Packet_VehicleSync(pkt);
                break;

            case ID_AIM_SYNC:
                Packet_AimSync(pkt);
                break;

            case ID_BULLET_SYNC:
                Packet_BulletSync(pkt);
                break;

            case ID_PLAYER_SYNC:
                Packet_PlayerSync(pkt);
                break;

            case ID_MARKERS_SYNC:
                Packet_MarkerSync(pkt);
                break;

            case ID_UNOCCUPIED_SYNC:
                Packet_UnoccupiedSync(pkt);
                break;

            case ID_TRAILER_SYNC:
                Packet_TrailerSync(pkt);
                break;

            case ID_PASSENGER_SYNC:
                Packet_PassengerSync(pkt);
                break;

            case ID_VOICE:
                Network::OnRaknetReceive(pkt);
                break;

            case ID_CUSTOM_RPC:
                Packet_CustomRPC(pkt);
                break;
        }

        m_pRakClient->DeallocatePacket(pkt);
    }
}

#define RPC_CUSTOM_SET_HUNGRY		0x29
#define RPC_CUSTOM_SET_BANK  0x2A
#define RPC_CUSTOM_SET_HANDLING		0x32
#define RPC_CUSTOM_SHOP_SHOW		0x50
#define RPC_CUSTOM_SHOP_HIDE		0x51
#define RPC_CUSTOM_SHOP_BUY		0x52
#define RPC_CUSTOM_SHOP_RESULT	0x53

#define NOTIFICATION_TEXT_MAX 255

static CVehicle* g_pShowroomPreviewVehicle = nullptr;
static int g_iShowroomPreviewModel = 411;
static int g_iShowroomPreviewColor = 0;

static float g_fShowroomPreviewX = -1400.8088f;
static float g_fShowroomPreviewY = 1946.1041f;
static float g_fShowroomPreviewZ = 50.2481f;
static float g_fShowroomPreviewA = 180.0f;

static void DestroyShowroomPreviewVehicle()
{
    if (g_pShowroomPreviewVehicle)
    {
        delete g_pShowroomPreviewVehicle;
        g_pShowroomPreviewVehicle = nullptr;
    }
}

static void ApplyShowroomPreviewColor(int colorIndex)
{
    if (colorIndex < 0)
        colorIndex = 0;

    g_iShowroomPreviewColor = colorIndex;

    if (!g_pShowroomPreviewVehicle || !g_pShowroomPreviewVehicle->m_pVehicle)
        return;

    uint8_t color = static_cast<uint8_t>(colorIndex);
    g_pShowroomPreviewVehicle->SetColor(color, color);
    g_pShowroomPreviewVehicle->UpdateColor();
    g_pShowroomPreviewVehicle->SetHealth(1000.0f);
    g_pShowroomPreviewVehicle->SetInvulnerable(true);
    g_pShowroomPreviewVehicle->SetZAngle(g_fShowroomPreviewA);
}

static bool CreateShowroomPreviewVehicle(int modelId)
{
    DestroyShowroomPreviewVehicle();

    g_iShowroomPreviewModel = modelId;

    g_pShowroomPreviewVehicle = new CVehicle(
            modelId,
            g_fShowroomPreviewX,
            g_fShowroomPreviewY,
            g_fShowroomPreviewZ,
            g_fShowroomPreviewA,
            false,  // bPreloaded
            false   // bSiren
    );

    if (!g_pShowroomPreviewVehicle || !g_pShowroomPreviewVehicle->m_pVehicle)
    {
        g_pShowroomPreviewVehicle = nullptr;
        Log("Showroom: failed to create preview vehicle model=%d", modelId);
        return false;
    }

    g_pShowroomPreviewVehicle->SetZAngle(g_fShowroomPreviewA);
    g_pShowroomPreviewVehicle->SetHealth(1000.0f);
    g_pShowroomPreviewVehicle->SetInvulnerable(true);
    g_pShowroomPreviewVehicle->LinkToInterior(0);

    ApplyShowroomPreviewColor(g_iShowroomPreviewColor);

    return true;
}


void CNetGame::Packet_CustomRPC(Packet *p)
{
    RakNet::BitStream bs((unsigned char*)p->data, p->length, false);
    bs.IgnoreBits(8); // skip packet id

    uint16_t rpcID = 0;
    bs.Read(rpcID);

    switch (rpcID)
    {

        // --- CALENDAR UI ---
        case RPC_CUSTOM_CALENDAR_SHOW:
        {
            int32_t hours = 0, day = 0, canTake = 0;
            bs.Read(hours);
            bs.Read(day);
            bs.Read(canTake);

            if (pJavaWrapper) pJavaWrapper->ShowCalendar(hours, day, canTake);
            FLog("RPC_CALENDAR_SHOW: hours=%d day=%d canTake=%d", hours, day, canTake);
            break;
        }

        case RPC_CUSTOM_CALENDAR_HIDE:
        {
            if (pJavaWrapper) pJavaWrapper->HideCalendar();
            FLog("RPC_CALENDAR_HIDE");
            break;
        }

        case RPC_CUSTOM_CALENDAR_UPDATE:
        {
            int32_t hours = 0, day = 0, canTake = 0;
            bs.Read(hours);
            bs.Read(day);
            bs.Read(canTake);

            if (pJavaWrapper) pJavaWrapper->UpdateCalendar(hours, day, canTake);
            FLog("RPC_CALENDAR_UPDATE: hours=%d day=%d canTake=%d", hours, day, canTake);
            break;
        }

            // --- SPAWN SELECTION UI ---
        case RPC_CUSTOM_SPAWN_SHOW:
        {
            int32_t selectedSpawnId = -1;
            std::vector<int> spawnIds;
            std::vector<std::string> titles;
            std::vector<bool> availability;
            std::vector<std::string> reasons;

            if (!ReadSpawnSelectionPayload(bs, selectedSpawnId, spawnIds, titles, availability, reasons))
            {
                Log("RPC_SPAWN_SHOW: failed to parse payload");
                break;
            }

            if (pJavaWrapper)
                pJavaWrapper->ShowSpawnSelection((int)selectedSpawnId, spawnIds, titles, availability, reasons);

            FLog("RPC_SPAWN_SHOW: selected=%d count=%d", (int)selectedSpawnId, (int)spawnIds.size());
            break;
        }

        case RPC_CUSTOM_SPAWN_HIDE:
        {
            if (pJavaWrapper)
                pJavaWrapper->HideSpawnSelection();

            FLog("RPC_SPAWN_HIDE");
            break;
        }

        case RPC_CUSTOM_SPAWN_UPDATE:
        {
            int32_t selectedSpawnId = -1;
            std::vector<int> spawnIds;
            std::vector<std::string> titles;
            std::vector<bool> availability;
            std::vector<std::string> reasons;

            if (!ReadSpawnSelectionPayload(bs, selectedSpawnId, spawnIds, titles, availability, reasons))
            {
                Log("RPC_SPAWN_UPDATE: failed to parse payload");
                break;
            }

            if (pJavaWrapper)
                pJavaWrapper->UpdateSpawnSelection((int)selectedSpawnId, spawnIds, titles, availability, reasons);

            FLog("RPC_SPAWN_UPDATE: selected=%d count=%d", (int)selectedSpawnId, (int)spawnIds.size());
            break;
        }

            // --- PREMIUM NOTIFICATION UI ---
        case RPC_CUSTOM_NOTIFICATION_SHOW:
        {
            uint8_t notifyType = 0;
            int32_t durationMs = 0;
            char text[NOTIFICATION_TEXT_MAX + 1];
            text[0] = '\0';

            if (!bs.Read(notifyType) || !bs.Read(durationMs) || !ReadCustomSmallString(bs, text, sizeof(text)))
            {
                Log("RPC_CUSTOM_NOTIFICATION_SHOW: invalid payload");
                break;
            }

            if (pJavaWrapper)
                pJavaWrapper->ShowPremiumNotification((int)notifyType, text, (int)durationMs);

            FLog("RPC_CUSTOM_NOTIFICATION_SHOW: type=%d duration=%d text_len=%d", (int)notifyType, (int)durationMs, (int)strlen(text));
            break;
        }

        case RPC_CUSTOM_NOTIFICATION_HIDE:
        {
            if (pJavaWrapper)
                pJavaWrapper->HidePremiumNotification();

            FLog("RPC_CUSTOM_NOTIFICATION_HIDE");
            break;
        }

        case RPC_CUSTOM_NOTIFICATION_UPDATE:
        {
            uint8_t notifyType = 0;
            int32_t durationMs = 0;
            char text[NOTIFICATION_TEXT_MAX + 1];
            text[0] = '\0';

            if (!bs.Read(notifyType) || !bs.Read(durationMs) || !ReadCustomSmallString(bs, text, sizeof(text)))
            {
                Log("RPC_CUSTOM_NOTIFICATION_UPDATE: invalid payload");
                break;
            }

            if (pJavaWrapper)
                pJavaWrapper->UpdatePremiumNotification((int)notifyType, text, (int)durationMs);

            FLog("RPC_CUSTOM_NOTIFICATION_UPDATE: type=%d duration=%d text_len=%d", (int)notifyType, (int)durationMs, (int)strlen(text));
            break;
        }


            // --- BATTLE PASS UI ---
        case RPC_CUSTOM_BATTLEPASS_SHOW:
        {
            std::string payload;
            if (!ReadBattlePassJsonPayload(bs, payload) || payload.empty())
                payload = BuildDefaultBattlePassJson();

            if (pJavaWrapper)
                pJavaWrapper->ShowBattlePass(payload.c_str());

            FLog("RPC_CUSTOM_BATTLEPASS_SHOW: json_len=%d", (int)payload.length());
            break;
        }

        case RPC_CUSTOM_BATTLEPASS_HIDE:
        {
            if (pJavaWrapper)
                pJavaWrapper->HideBattlePass();

            FLog("RPC_CUSTOM_BATTLEPASS_HIDE");
            break;
        }

        case RPC_CUSTOM_BATTLEPASS_UPDATE:
        {
            std::string payload;
            if (!ReadBattlePassJsonPayload(bs, payload) || payload.empty())
                payload = BuildDefaultBattlePassJson();

            if (pJavaWrapper)
                pJavaWrapper->UpdateBattlePass(payload.c_str());

            FLog("RPC_CUSTOM_BATTLEPASS_UPDATE: json_len=%d", (int)payload.length());
            break;
        }


            // --- DEATH SCREEN UI ---
        case RPC_CUSTOM_DEATH_SHOW:
        case RPC_CUSTOM_DEATH_UPDATE:
        {
            std::string title = ReadDeathSizedString(bs);
            std::string description = ReadDeathSizedString(bs);
            std::string killer = ReadDeathSizedString(bs);
            std::string weapon = ReadDeathSizedString(bs);
            std::string reason = ReadDeathSizedString(bs);

            int32_t canCallMedic = 0;
            int32_t medicCalled = 0;
            int32_t medicWait = 0;
            int32_t canHospital = 0;
            int32_t hospitalWait = 0;
            int32_t canSkipWait = 0;
            int32_t skipUsed = 0;

            if (!bs.Read(canCallMedic) || !bs.Read(medicCalled) || !bs.Read(medicWait) ||
                !bs.Read(canHospital) || !bs.Read(hospitalWait) || !bs.Read(canSkipWait) || !bs.Read(skipUsed))
            {
                Log("RPC_CUSTOM_DEATH_SHOW/UPDATE: invalid payload");
                break;
            }

            if (pJavaWrapper)
            {
                if (rpcID == RPC_CUSTOM_DEATH_SHOW)
                {
                    pJavaWrapper->ShowDeathScreen(title.c_str(), description.c_str(), killer.c_str(), weapon.c_str(), reason.c_str(),
                                                  (int)canCallMedic, (int)medicCalled, (int)medicWait,
                                                  (int)canHospital, (int)hospitalWait, (int)canSkipWait, (int)skipUsed);
                }
                else
                {
                    pJavaWrapper->UpdateDeathScreen(title.c_str(), description.c_str(), killer.c_str(), weapon.c_str(), reason.c_str(),
                                                    (int)canCallMedic, (int)medicCalled, (int)medicWait,
                                                    (int)canHospital, (int)hospitalWait, (int)canSkipWait, (int)skipUsed);
                }
            }

            FLog("RPC_CUSTOM_DEATH_%s: killer=%s weapon=%s reason=%s", rpcID == RPC_CUSTOM_DEATH_SHOW ? "SHOW" : "UPDATE", killer.c_str(), weapon.c_str(), reason.c_str());
            break;
        }

        case RPC_CUSTOM_DEATH_HIDE:
        {
            if (pJavaWrapper)
                pJavaWrapper->HideDeathScreen();

            FLog("RPC_CUSTOM_DEATH_HIDE");
            break;
        }

            // --- SHOWROOM UI ---
        case RPC_CAR_SHOWROOM_SHOW:
        {
            float x = 0.0f, y = 0.0f, z = 0.0f, a = 0.0f;
            int vw = 0, interior = 0;

            bs.Read(x);
            bs.Read(y);
            bs.Read(z);
            bs.Read(a);
            bs.Read(vw);
            bs.Read(interior);

            g_fShowroomPreviewX = x;
            g_fShowroomPreviewY = y;
            g_fShowroomPreviewZ = z;
            g_fShowroomPreviewA = a;

            g_bShowroomUiActive = true;

            Log("RPC_CAR_SHOWROOM_SHOW: pos=%f %f %f angle=%.2f vw=%d int=%d",
                x, y, z, a, vw, interior);

            ShowCarShowroomUi();
            CreateShowroomPreviewVehicle(g_iShowroomPreviewModel);
            break;
        }

        case RPC_CAR_SHOWROOM_HIDE:
        {
            g_bShowroomUiActive = false;
            HideCarShowroomUi();
            DestroyShowroomPreviewVehicle();

            if (pJavaWrapper) {
                pJavaWrapper->HideSpeed();
            }

            break;
        }
        case RPC_CAR_SHOWROOM_SET_BALANCE:
        {
            int money = 0;
            bs.Read(money);
            SetCarShowroomUiBalance(money);
            break;
        }

        case RPC_CAR_SHOWROOM_SELECT_VEH:
        {
            int modelId = 0;
            bs.Read(modelId);

            g_iShowroomPreviewModel = modelId;

            CreateShowroomPreviewVehicle(modelId);
            SelectCarShowroomVehicle(modelId);
            break;
        }
        case RPC_CAR_SHOWROOM_SELECT_CLR:
        {
            int modelId = 0;
            int colorIndex = 0;
            bs.Read(modelId);
            bs.Read(colorIndex);

            g_iShowroomPreviewColor = colorIndex;

            if (modelId > 0 && modelId != g_iShowroomPreviewModel)
            {
                g_iShowroomPreviewModel = modelId;
                CreateShowroomPreviewVehicle(modelId);
            }
            else
            {
                ApplyShowroomPreviewColor(colorIndex);
            }

            SelectCarShowroomVehicle(modelId);
            SelectCarShowroomColor(colorIndex);
            break;
        }

        case RPC_CAR_SHOWROOM_SET_TYPE:
        {
            char type[64];
            char clazz[64];
            type[0] = '\0';
            clazz[0] = '\0';

            ReadCustomSmallString(bs, type, sizeof(type));
            ReadCustomSmallString(bs, clazz, sizeof(clazz));

            SetCarShowroomUiType(type, clazz);
            break;
        }

        case RPC_CUSTOM_SET_HUNGRY:
        {
            float hungry = 0.0f, drinkk = 0.0f;
            bs.Read(hungry);
            bs.Read(drinkk);
            pUI->SetEat(hungry);
            pUI->SetDrink(drinkk);
            FLog("RPC_HUNGRY: hungry=%f drink=%f", hungry, drinkk);
            break;
        }

        case RPC_CUSTOM_SET_BANK:
        {
            uint32_t bank = 0;
            bs.Read(bank);
            pUI->SetBankMoney(bank);
            FLog("RPC_BANK: player bank = %u", bank);
            break;
        }

        case RPC_CUSTOM_SET_HANDLING:
        {
            Log("RPC_CUSTOM_SET_HANDLING");

            CVehiclePool* pVehiclePool = GetVehiclePool();
            uint16_t veh = 0;
            uint8_t value = 0;

            bs.Read(veh);
            bs.Read(value);

            std::vector<SHandlingData> comps;
            comps.reserve(value);

            for (uint8_t i = 0; i < value; i++)
            {
                uint8_t id = 0;
                float fvalue = 0.0f;
                bs.Read(id);
                bs.Read(fvalue);
                comps.emplace_back(id, fvalue, 0);
            }

            if (pVehiclePool && pVehiclePool->GetAt(veh))
                pVehiclePool->GetAt(veh)->SetHandlingData(comps);

            break;
        }

            // --- custom shop UI ---
        case RPC_CUSTOM_SHOP_SHOW:
        {
            int32_t balance = 0;
            int16_t biz = 0;
            uint8_t payType = 0;
            uint16_t shopId = 0;
            uint16_t itemsCount = 0;

            bs.Read(balance);
            bs.Read(biz);
            bs.Read(payType);
            bs.Read(shopId);
            bs.Read(itemsCount);

            std::vector<int> flatItems;
            flatItems.reserve(itemsCount * 5);

            for (uint16_t i = 0; i < itemsCount; ++i)
            {
                uint16_t slot = 0;
                uint16_t item = 0;
                int32_t price = 0;
                uint16_t stack = 1;
                uint8_t currency = 0;

                bs.Read(slot);
                bs.Read(item);
                bs.Read(price);
                bs.Read(stack);
                bs.Read(currency);

                flatItems.push_back((int)slot);
                flatItems.push_back((int)item);
                flatItems.push_back((int)price);
                flatItems.push_back((int)stack);
                flatItems.push_back((int)currency);
            }

            if (pJavaWrapper)
            {
                pJavaWrapper->ShowShop247(balance);
                pJavaWrapper->UpdateShop247Data((int)shopId, (int)biz, (int)payType,
                                                flatItems.empty() ? nullptr : flatItems.data(),
                                                (int)flatItems.size());
            }

            FLog("RPC_SHOP_SHOW: balance=%d biz=%d payType=%d shopId=%d items=%d",
                 (int)balance, (int)biz, (int)payType, (int)shopId, (int)itemsCount);
            break;
        }

        case RPC_CUSTOM_SHOP_HIDE:
        {
            if (pJavaWrapper)
                pJavaWrapper->HideShop247();

            FLog("RPC_SHOP_HIDE");
            break;
        }

        case RPC_CUSTOM_SHOP_RESULT:
        {
            uint8_t ok = 0;
            int32_t balance = 0;
            bs.Read(ok);
            bs.Read(balance);

            if (pJavaWrapper)
                pJavaWrapper->OnShop247Result((int)ok, (int)balance);

            FLog("RPC_SHOP_RESULT: ok=%d balance=%d", (int)ok, (int)balance);
            break;
        }

            // --- legacy check cash ---
        case 99:
        {
            FLog("RPC_CHECK_CASH");

            uint8_t bLen = 0, bLen1 = 0;
            uint16_t bVersion = 0;
            char szText[30];
            char szText1[30];

            memset(szText, 0, sizeof(szText));
            memset(szText1, 0, sizeof(szText1));

            bs.Read(bLen);
            if (bLen >= sizeof(szText) - 1)
                break;

            bs.Read(&szText[0], bLen);

            bs.Read(bLen1);
            if (bLen1 >= sizeof(szText1) - 1)
                break;

            bs.Read(&szText1[0], bLen1);

            bs.Read(bVersion);

            RwTexture* pCashTexture = (RwTexture*)CUtil::LoadTextureFromDB(szText1, szText);

            int iVersion = 0;
            if (pCashTexture)
            {
                iVersion = (int)bVersion;
                RwTextureDestroy(pCashTexture);
            }

            RakNet::BitStream bsParams;
            bsParams.Write((uint8_t)251);
            bsParams.Write((uint32_t)99);
            bsParams.Write(iVersion);

            m_pRakClient->Send(&bsParams, SYSTEM_PRIORITY, RELIABLE, 0);
            break;
        }

        default:
            break;
    }
}

void CNetGame::ShutdownForGameModeRestart()
{
    SpeakerList::Hide();
    MicroIcon::Hide();
    Network::OnRaknetDisconnect();

    for (PLAYERID playerId = 0; playerId < MAX_PLAYERS; playerId++)
    {
        CRemotePlayer* pRemotePlayer = GetPlayerPool()->GetAt(playerId);
        if (pRemotePlayer) {
            pRemotePlayer->SetTeam(NO_TEAM);
            pRemotePlayer->ResetAllSyncAttributes();
        }
    }

    GetPlayerPool()->GetLocalPlayer()->ResetAllSyncAttributes();
    GetPlayerPool()->GetLocalPlayer()->ToggleSpectating(false);
    GameResetStats();

    if (pAudioStream) {
        pAudioStream->Stop(true);
    }

    SetGameState(GAMESTATE_RESTARTING);
    GetPlayerPool()->DeactivateAll();
    GetPlayerPool()->Process();
    ResetVehiclePool();
    ResetActorPool();
    ResetTextDrawPool();
    ResetGangZonePool();
    Reset3DTextLabelPool();
    ResetPickupPool();
    ResetObjectPool();
    ResetMenuPool();

    m_pNetSet->bDisableInteriorEnterExits = false;
    m_pNetSet->fNameTagDrawDistance = 70.0f;
    m_pNetSet->byteWorldTime_Hour = 12;
    m_pNetSet->byteWorldTime_Minute = 0;
    m_pNetSet->byteWeather = 1;
    m_pNetSet->byteHoldTime = 1;
    m_pNetSet->bNameTagLOS = true;
    m_pNetSet->bUseCJWalk = false;
    pGame->ToggleCJWalk(false);
    m_pNetSet->fGravity = 0.008f;
    m_pNetSet->iDeathDropMoney = 0;

    pGame->m_bCheckpointsEnabled = false;
    pGame->m_bRaceCheckpointsEnabled = false;

    pGame->FindPlayerPed()->m_pPed->SetInterior(0, true);
    pGame->ResetLocalMoney();
    pGame->FindPlayerPed()->SetDead();
    pGame->FindPlayerPed()->SetArmour(0.0f);
    pGame->EnableZoneNames(false);
    m_pNetSet->bZoneNames = false;
    GameResetRadarColors();
    pGame->SetGravity(m_pNetSet->fGravity);
    pGame->SetWantedLevel(0);
    pGame->EnableClock(false);

    SpeakerList::Hide();
    MicroIcon::Hide();
    Network::OnRaknetDisconnect();

    if (pUI) pUI->chat()->addInfoMessage("Text");
}

void CNetGame::ProcessPools()
{
    if (GetPlayerPool()) {
        GetPlayerPool()->Process();
    }

    if(GetVehiclePool()) {
        GetVehiclePool()->Process();
    }

    if (GetPickupPool()) {
        GetPickupPool()->Process();
    }
}

void CNetGame::ProcessLoadingScreen()
{
    CPlayerPed* pPlayerPed = pGame->FindPlayerPed();
    if (pPlayerPed->IsInVehicle()) {
        pPlayerPed->RemoveFromVehicleAndPutAt(1093.4, -2036.5, 82.710602);
    }
    else {
        pPlayerPed->m_pPed->SetPosn(1133.0504, -2038.4034, 69.099998);
    }

    CCamera::SetPosition(1093.0, -2036.0, 90.0, 0.0, 0.0, 0.0);
    CCamera::LookAtPoint(384.0, -1557.0, 20.0, 2);
    pGame->SetWorldWeather(1);
    pGame->DisplayHUD(false);
}

void CNetGame::ProcessConnecting()
{
    if (GetTickCount() - m_dwLastConnectAttempt > 1000)
    {
        if (pUI) pUI->chat()->addDebugMessage("Text");

        m_pRakClient->Connect(m_szHostOrIp, m_iPort, 0, 0, 2);
        Network::OnRaknetConnect(m_szHostOrIp, m_iPort);

        m_dwLastConnectAttempt = GetTickCount();
        SetGameState(GAMESTATE_CONNECTING);
    }
}

void gen_auth_key(char buf[260], char* auth_in);
void CNetGame::Packet_AuthKey(Packet *pkt)
{
    uint8_t byteAuthLen;
    char szAuth[260], szAuthKey[269];

    RakNet::BitStream bsAuth((unsigned char*)pkt->data, pkt->length, false);

    if (GetGameState() < GAMESTATE_WAIT_CONNECT || GetGameState() > GAMESTATE_AWAIT_JOIN) return;

    bsAuth.IgnoreBits(8);
    bsAuth.Read(byteAuthLen);
    bsAuth.Read(szAuth, byteAuthLen);
    szAuth[byteAuthLen] = '\0';

    gen_auth_key(szAuthKey, szAuth);
    uint8_t byteAuthKeyLen = strlen(szAuthKey);

    RakNet::BitStream bsKey;
    bsKey.Write((uint8_t)ID_AUTH_KEY);
    bsKey.Write(byteAuthKeyLen);
    bsKey.Write(szAuthKey, byteAuthKeyLen);
    m_pRakClient->Send(&bsKey, SYSTEM_PRIORITY, RELIABLE, 0);
}

void CNetGame::Packet_ConnectAttemptFailed(Packet *pkt)
{
    if (pUI) pUI->chat()->addDebugMessage("Text");
    if (pAudioStream) {
        pAudioStream->Stop(true);
    }
    SpeakerList::Hide();
    MicroIcon::Hide();
    SetGameState(GAMESTATE_WAIT_CONNECT);
}

void CNetGame::Packet_NoFreeIncomingConnections(Packet *pkt)
{
    if(pUI) pUI->chat()->addDebugMessage("Text");
    SpeakerList::Hide();
    MicroIcon::Hide();
    SetGameState(GAMESTATE_WAIT_CONNECT);
}

void CNetGame::Packet_DisconnectionNotification(Packet *pkt)
{
    if (pUI) pUI->chat()->addDebugMessage("Text");
    if (pAudioStream) {
        pAudioStream->Stop(true);
    }
    m_pRakClient->Disconnect(2000);
}

void CNetGame::Packet_ConnectionSucceeded(Packet *pkt)
{
    RakNet::BitStream bsSuccAuth(pkt->data, pkt->length, true);
    PLAYERID MyPlayerID;
    unsigned int uiChallenge;
    int iVersion = 4057;
    uint8_t byteMod = 1;

    bsSuccAuth.IgnoreBits(8);	// packetId
    bsSuccAuth.IgnoreBits(32);	// binaryAddress
    bsSuccAuth.IgnoreBits(16);	// port

    bsSuccAuth.Read(MyPlayerID);
    bsSuccAuth.Read(uiChallenge);
    uiChallenge ^= iVersion;

    if (pUI) pUI->chat()->addDebugMessage("Text");

    SetGameState(GAMESTATE_AWAIT_JOIN);

    uint8_t byteNameLen = strlen(GetPlayerPool()->GetLocalPlayerName());
    uint8_t byteAuthBSLen = strlen(AUTH_BS);
    uint8_t byteClientVerLen = strlen(SAMP_VERSION);


    RakNet::BitStream bsSend;
    bsSend.Write(iVersion);
    bsSend.Write(byteMod);
    bsSend.Write(byteNameLen);
    bsSend.Write(GetPlayerPool()->GetLocalPlayerName(), byteNameLen);
    bsSend.Write(uiChallenge);
    bsSend.Write(byteAuthBSLen);
    bsSend.Write(AUTH_BS, byteAuthBSLen);
    bsSend.Write(byteClientVerLen);
    bsSend.Write(SAMP_VERSION, byteClientVerLen);

    Network::OnRaknetRpc(RPC_ClientJoin, bsSend);
    m_pRakClient->RPC(&RPC_ClientJoin, &bsSend, HIGH_PRIORITY, RELIABLE, 0, false, UNASSIGNED_NETWORK_ID, nullptr);

    SpeakerList::Hide();
    MicroIcon::Hide();
}

void CNetGame::Packet_FailedInitializeEncription(Packet *pkt)
{
    if (pUI) pUI->chat()->addDebugMessage("Text");
}

void CNetGame::Packet_ConnectionBanned(Packet *pkt)
{
    if (pUI) pUI->chat()->addDebugMessage("Text");
}

void CNetGame::Packet_InvalidPassword(Packet *pkt)
{
    if (pUI) pUI->chat()->addDebugMessage("Text");
    m_pRakClient->Disconnect(0);
}

void CNetGame::Packet_ConnectionLost(Packet *pkt)
{
    if (m_pRakClient) {
        m_pRakClient->Disconnect(0);
    }

    if (pUI) pUI->chat()->addDebugMessage("Text");
    ShutdownForGameModeRestart();

    CPlayerPool *pPlayerPool = GetPlayerPool();
    if (pPlayerPool) {
        for (PLAYERID playerId = 0; playerId < MAX_PLAYERS; playerId++) {
            if (pPlayerPool->GetSlotState(playerId) == true) {
                pPlayerPool->Delete(playerId, 0);
            }
        }
    }

    if (pAudioStream) {
        pAudioStream->Stop(true);
    }

    SetGameState(GAMESTATE_WAIT_CONNECT);

    SpeakerList::Hide();
    MicroIcon::Hide();
}

void CNetGame::Packet_PlayerSync(Packet *pkt)
{
    RakNet::BitStream bsData(pkt->data, pkt->length, false);
    ONFOOT_SYNC_DATA ofSync;
    uint32_t dwTime = 0;
    uint8_t bytePacketId;
    PLAYERID playerId;

    bool bHasLR, bHasUD;

    if (GetGameState() != GAMESTATE_CONNECTED) return;

    memset(&ofSync, 0, sizeof(ONFOOT_SYNC_DATA));

    bsData.Read(bytePacketId);
    bsData.Read(playerId);

    bsData.Read(bHasLR);
    if (bHasLR) {
        bsData.Read(ofSync.lrAnalog);
    }

    bsData.Read(bHasUD);
    if (bHasUD) {
        bsData.Read(ofSync.udAnalog);
    }

    bsData.Read(ofSync.wKeys);
    bsData.Read((char*)&ofSync.vecPos, sizeof(CVector));
    float w, x, y, z;
    bsData.ReadNormQuat(w, x, y, z);
    ofSync.quat.Set(x, y, z, w);

    uint8_t byteHealthArmour;
    uint8_t byteArmTemp = 0, byteHlTemp = 0;

    bsData.Read(byteHealthArmour);
    byteArmTemp = (byteHealthArmour & 0x0F);
    byteHlTemp = (byteHealthArmour >> 4);

    if (byteArmTemp == 0xF) ofSync.byteArmour = 100;
    else if (byteArmTemp == 0) ofSync.byteArmour = 0;
    else ofSync.byteArmour = byteArmTemp * 7;

    if (byteHlTemp == 0xF) ofSync.byteHealth = 100;
    else if (byteHlTemp == 0) ofSync.byteHealth = 0;
    else ofSync.byteHealth = byteHlTemp * 7;

    uint8_t byteCurrentWeapon = 0;
    bsData.Read(byteCurrentWeapon);
    ofSync.byteCurrentWeapon ^= (byteCurrentWeapon ^ ofSync.byteCurrentWeapon) & 0x3F;

    bsData.Read(ofSync.byteSpecialAction);
    bsData.ReadVector(ofSync.vecMoveSpeed.x, ofSync.vecMoveSpeed.y, ofSync.vecMoveSpeed.z);

    bool bHasVehicleSurfingInfo;
    bsData.Read(bHasVehicleSurfingInfo);
    if (bHasVehicleSurfingInfo)
    {
        bsData.Read(ofSync.wSurfID);
        bsData.Read(ofSync.vecSurfOffsets.x);
        bsData.Read(ofSync.vecSurfOffsets.y);
        bsData.Read(ofSync.vecSurfOffsets.z);
    }
    else
        ofSync.wSurfID = INVALID_VEHICLE_ID;

    bool bHasAnimation;
    bsData.Read(bHasAnimation);
    if (bHasAnimation) {
        bsData.Read(ofSync.dwAnimation);
    }
    else {
        ofSync.dwAnimation = 0x80000000;
    }

    CRemotePlayer *pRemotePlayer = GetPlayerPool()->GetAt(playerId);
    if (pRemotePlayer) {
        pRemotePlayer->StoreOnFootFullSyncData(&ofSync, 0);
    }
}

void CNetGame::Packet_VehicleSync(Packet* pkt)
{
    RakNet::BitStream bsData(pkt->data, pkt->length, false);
    uint32_t dwTime = 0;
    uint8_t bytePacketId;
    INCAR_SYNC_DATA icSync;
    PLAYERID PlayerID;

    if (GetGameState() != GAMESTATE_CONNECTED) return;

    memset(&icSync, 0, sizeof(INCAR_SYNC_DATA));

    bsData.Read(bytePacketId);
    bsData.Read(PlayerID);
    bsData.Read(icSync.VehicleID);
    bsData.Read(icSync.lrAnalog);
    bsData.Read(icSync.udAnalog);
    bsData.Read(icSync.wKeys);

    float w, x, y, z;
    bsData.ReadNormQuat(w, x, y, z);
    icSync.quat.Set(x, y, z, w);

    bsData.Read((char*)& icSync.vecPos, sizeof(CVector));
    bsData.ReadVector(icSync.vecMoveSpeed.x, icSync.vecMoveSpeed.y, icSync.vecMoveSpeed.z);

    uint16_t wTempVehicleHealth;
    bsData.Read(wTempVehicleHealth);
    icSync.fCarHealth = (float)wTempVehicleHealth;

    uint8_t byteHealthArmour;
    uint8_t byteArmTemp = 0, byteHlTemp = 0;

    bsData.Read(byteHealthArmour);
    byteArmTemp = (byteHealthArmour & 0x0F);
    byteHlTemp = (byteHealthArmour >> 4);

    if (byteArmTemp == 0xF) icSync.bytePlayerArmour = 100;
    else if (byteArmTemp == 0) icSync.bytePlayerArmour = 0;
    else icSync.bytePlayerArmour = byteArmTemp * 7;

    if (byteHlTemp == 0xF) icSync.bytePlayerHealth = 100;
    else if (byteHlTemp == 0) icSync.bytePlayerHealth = 0;
    else icSync.bytePlayerHealth = byteHlTemp * 7;

    uint8_t byteTempWeapon;
    bsData.Read(byteTempWeapon);
    icSync.byteCurrentWeapon ^= (byteTempWeapon ^ icSync.byteCurrentWeapon) & 0x3F;

    bool bCheck;

    bsData.Read(bCheck);
    if (bCheck) icSync.byteSirenOn = 1;
    bsData.Read(bCheck);
    if (bCheck) icSync.byteLandingGearState = 1;
    bsData.Read(bCheck);
    if (bCheck) bsData.Read(icSync.fTrainSpeed);
    bsData.Read(bCheck);
    if (bCheck) bsData.Read(icSync.TrailerID);

    CRemotePlayer* pRemotePlayer = GetPlayerPool()->GetAt(PlayerID);
    if (pRemotePlayer) {
        pRemotePlayer->StoreInCarFullSyncData(&icSync, 0);
    }
}

void CNetGame::Packet_AimSync(Packet* pkt)
{
    RakNet::BitStream bsData(pkt->data, pkt->length, false);

    uint8_t bytePacketId;
    PLAYERID PlayerId;
    AIM_SYNC_DATA aimSync;
    bsData.Read(bytePacketId);
    bsData.Read(PlayerId);
    bsData.Read((char*)& aimSync, sizeof(AIM_SYNC_DATA));

    CRemotePlayer* pPlayer = m_pPools->pPlayerPool->GetAt(PlayerId);
    if (pPlayer)
        pPlayer->StoreAimFullSyncData(&aimSync);
}

void CNetGame::Packet_BulletSync(Packet* pkt)
{
    uint8_t bytePacketID;
    uint16_t PlayerID;
    BULLET_SYNC_DATA btSync;
    RakNet::BitStream  bsBulletSync((unsigned char*)pkt->data, pkt->length, false);

    if (GetGameState() != GAMESTATE_CONNECTED) return;

    bsBulletSync.Read(bytePacketID);
    bsBulletSync.Read(PlayerID);
    bsBulletSync.Read((char*)&btSync, sizeof(BULLET_SYNC_DATA));
    CPlayerPool* pPlayerPool = GetPlayerPool();
    CRemotePlayer* pRemotePlayer = pPlayerPool->GetAt(PlayerID);
    if (pRemotePlayer)
    {
        pRemotePlayer->StoreBulletFullSyncData(&btSync);
    }
}

void CNetGame::Packet_PassengerSync(Packet* pkt)
{
    RakNet::BitStream bsData(pkt->data, pkt->length, false);

    if (GetGameState() == GAMESTATE_CONNECTED)
    {
        uint8_t bytePacketId;
        PLAYERID PlayerID;
        PASSENGER_SYNC_DATA psSync;

        bsData.Read(bytePacketId);
        bsData.Read(PlayerID);
        bsData.Read((char*)& psSync, sizeof(PASSENGER_SYNC_DATA));

        CRemotePlayer* pRemotePlayer = GetPlayerPool()->GetAt(PlayerID);
        if (pRemotePlayer) {
            pRemotePlayer->StorePassengerFullSyncData(&psSync);
        }
    }
}

void CNetGame::Packet_MarkerSync(Packet *pkt)
{
    if(m_iGameState != GAMESTATE_CONNECTED) return;

    uint8_t bytePacketId;
    int	iNumberOfPlayers;
    PLAYERID playerId;
    bool bIsPlayerActive;
    short sPos[3];

    RakNet::BitStream bsMarkersSync((unsigned char *)pkt->data, pkt->length, false);
    bsMarkersSync.Read(bytePacketId);
    bsMarkersSync.Read(iNumberOfPlayers);
    if(iNumberOfPlayers)
    {
        for(int i = 0; i < iNumberOfPlayers; i++)
        {
            bsMarkersSync.Read(playerId);
            bsMarkersSync.ReadCompressed(bIsPlayerActive);

            if(bIsPlayerActive)
            {
                bsMarkersSync.Read(sPos[0]);
                bsMarkersSync.Read(sPos[1]);
                bsMarkersSync.Read(sPos[2]);
            }

            if(playerId >= 0 && playerId < MAX_PLAYERS && GetPlayerPool()->GetSlotState(playerId))
            {
                CRemotePlayer *pPlayer = GetPlayerPool()->GetAt(playerId);
                if(pPlayer)
                {
                    if(bIsPlayerActive)
                        pPlayer->ShowGlobalMarker(sPos[0], sPos[1], sPos[2]);
                    else
                        pPlayer->HideGlobalMarker();
                }
            }
        }
    }
}

void CNetGame::UpdatePlayerScoresAndPings()
{
    static uint32_t dwLastUpdateTick = 0;

    if ((GetTickCount() - dwLastUpdateTick) >= 3000) {
        dwLastUpdateTick = GetTickCount();
        RakNet::BitStream bsParams;
        m_pRakClient->RPC(&RPC_UpdateScoresPingsIPs, &bsParams, HIGH_PRIORITY, RELIABLE, 0, false, UNASSIGNED_NETWORK_ID, NULL);
    }
}

void CNetGame::SendDialogResponse(uint16_t wDialogID, uint8_t byteButtonID, uint16_t wListBoxItem, const char* szInput)
{
    if (GetGameState() != GAMESTATE_CONNECTED) return;

    uint8_t length = strlen(szInput);

    RakNet::BitStream bsSend;
    bsSend.Write(wDialogID);
    bsSend.Write(byteButtonID);
    bsSend.Write(wListBoxItem);
    bsSend.Write(length);
    bsSend.Write(szInput, length);
    m_pRakClient->RPC(&RPC_DialogResponse, &bsSend, HIGH_PRIORITY, RELIABLE_ORDERED, 0, false, UNASSIGNED_NETWORK_ID, nullptr);
}

void CNetGame::SendChatMessage(const char* szMsg)
{
    if (GetGameState() != GAMESTATE_CONNECTED) return;

    RakNet::BitStream bsSend;
    uint8_t byteTextLen = strlen(szMsg);

    bsSend.Write(byteTextLen);
    bsSend.Write(szMsg, byteTextLen);

    m_pRakClient->RPC(&RPC_Chat, &bsSend, HIGH_PRIORITY, RELIABLE, 0, false, UNASSIGNED_NETWORK_ID, NULL);
}

void CNetGame::SendChatCommand(const char* szCommand)
{
    if (GetGameState() != GAMESTATE_CONNECTED) return;

    RakNet::BitStream bsParams;
    int iStrlen = strlen(szCommand);

    bsParams.Write(iStrlen);
    bsParams.Write(szCommand, iStrlen);
    m_pRakClient->RPC(&RPC_ServerCommand, &bsParams, HIGH_PRIORITY, RELIABLE, 0, false, UNASSIGNED_NETWORK_ID, NULL);
}

void CNetGame::SendCustomShopBuy(uint16_t shopId, int16_t biz, uint16_t slot, uint16_t count)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomShopBuy: shopId=%u biz=%d slot=%u count=%u", (unsigned)shopId, (int)biz, (unsigned)slot, (unsigned)count);

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_SHOP_BUY);
    bsParams.Write((uint16_t)shopId);
    bsParams.Write((int16_t)biz);
    bsParams.Write((uint16_t)slot);
    bsParams.Write((uint16_t)count);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomShopHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomShopHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_SHOP_HIDE);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomShowroomHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomShowroomHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CAR_SHOWROOM_HIDE);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomShowroomSelectVehicle(int modelId)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomShowroomSelectVehicle: modelId=%d", modelId);

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CAR_SHOWROOM_SELECT_VEH);
    bsParams.Write((int32_t)modelId);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomShowroomSelectColor(int modelId, int colorIndex)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomShowroomSelectColor: modelId=%d colorIndex=%d", modelId, colorIndex);

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CAR_SHOWROOM_SELECT_CLR);
    bsParams.Write((int32_t)modelId);
    bsParams.Write((int32_t)colorIndex);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomShowroomBuy(int modelId, int colorIndex)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CAR_SHOWROOM_BUY);
    bsParams.Write((int32_t)modelId);
    bsParams.Write((int32_t)colorIndex);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomShowroomTestDrive(int modelId, int colorIndex)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CAR_SHOWROOM_TESTDRIVE);
    bsParams.Write((int32_t)modelId);
    bsParams.Write((int32_t)colorIndex);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomCalendarTake()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomCalendarTake");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_CALENDAR_TAKE_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomCalendarHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomCalendarHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_CALENDAR_HIDE_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomSpawnSelect(int spawnId)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomSpawnSelect: spawnId=%d", spawnId);

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_SPAWN_SELECT_SRV);
    bsParams.Write((int32_t)spawnId);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomSpawnHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomSpawnHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_SPAWN_HIDE_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomNotificationHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomNotificationHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_NOTIFICATION_HIDE);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}


void CNetGame::SendCustomBattlePassClaimReward(int level, int premium)
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassClaimReward: level=%d premium=%d", level, premium);

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_CLAIM_SRV);
    bsParams.Write((int32_t)level);
    bsParams.Write((uint8_t)(premium ? 1 : 0));

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomBattlePassBuyPremium()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassBuyPremium");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_BUY_PREM);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomBattlePassBuyLevel()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassBuyLevel");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_BUY_LEVEL);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomBattlePassOpenTasks()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassOpenTasks");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_OPEN_TASKS);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomBattlePassOpenMain()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassOpenMain");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_OPEN_MAIN);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomBattlePassOpenBuy()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassOpenBuy");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_OPEN_BUY);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomBattlePassHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomBattlePassHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_BATTLEPASS_HIDE_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}


void CNetGame::SendCustomDeathCallMedic()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomDeathCallMedic");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_DEATH_CALL_MEDIC_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomDeathToHospital()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomDeathToHospital");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_DEATH_HOSPITAL_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomDeathSkipWait()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomDeathSkipWait");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_DEATH_SKIPWAIT_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}

void CNetGame::SendCustomDeathHide()
{
    if (GetGameState() != GAMESTATE_CONNECTED || !m_pRakClient) return;

    FLog("SendCustomDeathHide");

    RakNet::BitStream bsParams;
    bsParams.Write((uint8_t)ID_CUSTOM_RPC);
    bsParams.Write((uint16_t)RPC_CUSTOM_DEATH_HIDE_SRV);

    m_pRakClient->Send(&bsParams, HIGH_PRIORITY, RELIABLE_ORDERED, 0);
}


void CNetGame::SetMapIcon(uint8_t byteIconID, float fPosX, float fPosY, float fPosZ, uint8_t byteType, uint32_t dwColor, uint8_t byteStyle)
{
    if (m_dwMapIcon[byteIconID] != 0) {
        DisableMapIcon(byteIconID);
    }

    m_dwMapIcon[byteIconID] = pGame->CreateRadarMarkerIcon(byteType, fPosX, fPosY, fPosZ, dwColor, byteStyle);
}

void CNetGame::DisableMapIcon(uint8_t byteIconID)
{
    ScriptCommand(&disable_marker, m_dwMapIcon[byteIconID]);
    m_dwMapIcon[byteIconID] = 0;
}

void CNetGame::ResetVehiclePool()
{
    if (m_pPools->pVehiclePool) {
        delete m_pPools->pVehiclePool;
    }
    m_pPools->pVehiclePool = new CVehiclePool();
}

void CNetGame::ResetActorPool()
{
    if (m_pPools->pActorPool) {
        delete m_pPools->pActorPool;
    }
    m_pPools->pActorPool = new CActorPool();
}

void CNetGame::ResetTextDrawPool()
{
    if (m_pPools->pTextDrawPool) {
        delete m_pPools->pTextDrawPool;
    }
    m_pPools->pTextDrawPool = new CTextDrawPool();
}

void CNetGame::ResetGangZonePool()
{
    if (m_pPools->pGangZonePool) {
        delete m_pPools->pGangZonePool;
    }
    m_pPools->pGangZonePool = new CGangZonePool();
}

void CNetGame::Reset3DTextLabelPool()
{
    if (m_pPools->pTextLabelPool) {
        delete m_pPools->pTextLabelPool;
    }
    m_pPools->pTextLabelPool = new C3DTextLabelPool();
}

void CNetGame::ResetMapIcons()
{
    for (int i = 0; i < MAX_MAP_ICONS; i++)
    {
        if (m_dwMapIcon[i]) {
            ScriptCommand(&disable_marker, m_dwMapIcon[i]);
            m_dwMapIcon[i] = 0;
        }
    }
}

void CNetGame::ResetPickupPool()
{
    if (m_pPools->pPickupPool) {
        delete m_pPools->pPickupPool;
    }
    m_pPools->pPickupPool = new CPickupPool();
}

void CNetGame::ResetObjectPool()
{
    if (m_pPools->pObjectPool) {
        delete m_pPools->pObjectPool;
    }
    m_pPools->pObjectPool = new CObjectPool();
}

void CNetGame::ResetMenuPool()
{
    if (m_pPools->pMenuPool) {
        delete m_pPools->pMenuPool;
    }
    m_pPools->pMenuPool = new CMenuPool();
}

void CNetGame::InitGameLogic()
{
    m_pNetSet->fWorldBounds[0] = 20000.0f;
    m_pNetSet->fWorldBounds[1] = -20000.0f;
    m_pNetSet->fWorldBounds[2] = 20000.0f;
    m_pNetSet->fWorldBounds[3] = -20000.0f;
}

void CNetGame::SendPrevClass()
{
    CPlayerPool* pPlayerPool = GetPlayerPool();
    if (pPlayerPool)
    {
        pPlayerPool->GetLocalPlayer()->SendPrevClass();
    }
}

void CNetGame::SendSpawn()
{
    CPlayerPool* pPlayerPool = GetPlayerPool();
    if (pPlayerPool)
    {
        pPlayerPool->GetLocalPlayer()->SendSpawn();
    }
}

void CNetGame::SendNextClass()
{
    CPlayerPool* pPlayerPool = GetPlayerPool();
    if (pPlayerPool)
    {
        pPlayerPool->GetLocalPlayer()->SendNextClass();
    }
}

void CNetGame::Packet_TrailerSync(Packet *pkt)
{
    if(GetGameState() != GAMESTATE_CONNECTED) return;

    uint8_t bytePacketId;
    PLAYERID playerId;

    TRAILER_SYNC_DATA trSync;
    memset(&trSync, 0, sizeof(TRAILER_SYNC_DATA));

    RakNet::BitStream bsTrailerSync((unsigned char *)pkt->data, pkt->length, false);
    bsTrailerSync.Read(bytePacketId);
    bsTrailerSync.Read(playerId);
    bsTrailerSync.Read((char*)&trSync, sizeof(TRAILER_SYNC_DATA));

    if(GetPlayerPool())
    {
        CRemotePlayer *pPlayer = GetPlayerPool()->GetAt(playerId);
        if(pPlayer)
            pPlayer->StoreTrailerFullSyncData(&trSync);
    }
}

void CNetGame::Packet_UnoccupiedSync(Packet *pkt)
{
    if(m_iGameState != GAMESTATE_CONNECTED) return;

    uint8_t bytePacketId;
    PLAYERID playerId;

    UNOCCUPIED_SYNC_DATA unocSync;
    memset(&unocSync, 0, sizeof(UNOCCUPIED_SYNC_DATA));

    RakNet::BitStream bsUnocSync((unsigned char *)pkt->data, pkt->length, false);
    bsUnocSync.Read(bytePacketId);
    bsUnocSync.Read(playerId);
    bsUnocSync.Read((char*)&unocSync,sizeof(UNOCCUPIED_SYNC_DATA));

    if(GetPlayerPool())
    {
        CRemotePlayer *pPlayer = GetPlayerPool()->GetAt(playerId);
        if(pPlayer)
            pPlayer->StoreUnoccupiedSyncData(&unocSync);
    }
}

void CNetGame::cp1251_to_utf8(char *btn, char *buff) {

}