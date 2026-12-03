#pragma once

#include "main.h"

#include <string>
#include <vector>

#define EXCEPTION_CHECK(env) \
    if ((env)->ExceptionCheck()) \
    { \
        (env)->ExceptionDescribe(); \
        (env)->ExceptionClear(); \
        return; \
    }

class CJavaWrapper
{
public:
    CJavaWrapper(JNIEnv *env, jobject activity);
    ~CJavaWrapper() {};

    const char* GetClipboardString();
    void SetPauseState(bool pause);
    void ShowLoadingScreen();
    void HideLoadingScreen();
    void ShowTab();
    void HideTab();
    void SetTab(int id, char* names, int score, int pings);
    void ClearTab();

    void UpdateHudInfo(int health, int armour, int weaponid, int ammo, int ammoinclip, int money, int wanted, int eat, int drink, int bankMoney, int playerid);
    void ShowHud();
    void HideHud();

    void ShowNotification(int type, char *text, int duration, char *actionforBtn, char *textBtn);

    void UpdateSpeedInfo(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock);
    void ShowSpeed();
    void HideSpeed();
    void ShowHudLogo();
    void HideHudLogo();

    void ShowTabWindow();
    void SetTabStat(int id, char* name, int score, int ping);

    void ShowKeyboard();
    void HideKeyboard();

    void exitGame();
    jstring NewStringCp1251(JNIEnv *env, const char *str);
    jbyteArray as_byte_array(unsigned char* buf, int len) {
        JNIEnv* p;
        javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
        jbyteArray array = p->NewByteArray (len);
        p->SetByteArrayRegion (array, 0, len, reinterpret_cast<jbyte*>(buf));
        return array;
    }

    void ShowDialog(int dialogStyle, int dialogID, char* title, char* text, char* button1, char* button2);

    void ShowEditObject();
    void HideEditObject();

    // Shop 24/7 UI (custom RPC)
    void ShowShop247(int balance);
    void HideShop247();

    // Car showroom UI (custom RPC)
    void ShowCarShowroom(int balance);
    void HideCarShowroom();

    // Calendar UI (custom RPC)
    void ShowCalendar(int hours, int day, int canTake);
    void HideCalendar();
    void UpdateCalendar(int hours, int day, int canTake);

    // Spawn selection UI (custom RPC)
    void ShowSpawnSelection(int selectedSpawnId, const std::vector<int>& spawnIds, const std::vector<std::string>& titles, const std::vector<bool>& availability, const std::vector<std::string>& reasons);
    void HideSpawnSelection();
    void UpdateSpawnSelection(int selectedSpawnId, const std::vector<int>& spawnIds, const std::vector<std::string>& titles, const std::vector<bool>& availability, const std::vector<std::string>& reasons);

    // Premium notification UI (custom RPC)
    void ShowPremiumNotification(int type, const char* text, int durationMs);
    void HidePremiumNotification();
    void UpdatePremiumNotification(int type, const char* text, int durationMs);

    // Battle Pass UI (custom RPC)
    void ShowBattlePass(const char* json);
    void HideBattlePass();
    void UpdateBattlePass(const char* json);

    // Death screen UI (custom RPC)
    void ShowDeathScreen(const char* title, const char* description, const char* killer, const char* weapon, const char* reason,
                         int canCallMedic, int medicCalled, int medicWait, int canHospital, int hospitalWait,
                         int canSkipWait, int skipUsed);
    void HideDeathScreen();
    void UpdateDeathScreen(const char* title, const char* description, const char* killer, const char* weapon, const char* reason,
                           int canCallMedic, int medicCalled, int medicWait, int canHospital, int hospitalWait,
                           int canSkipWait, int skipUsed);

    jobject activity;
    jmethodID s_setPauseState;
    jmethodID s_showLoadingScreen;
    jmethodID s_hideLoadingScreen;
    jmethodID s_ShowDialog;
    jmethodID s_showTab;
    jmethodID s_setTab;
    jmethodID s_clearTab;
    jmethodID s_hideTab;
    jmethodID s_showInputLayout;
    jmethodID s_hideInputLayout;
    jmethodID s_exitGame;
    jmethodID s_showEditObject;
    jmethodID s_hideEditObject;

    jmethodID s_showTabWindow;
    jmethodID s_setTabStat;

    jmethodID s_showHud;
    jmethodID s_hideHud;
    jmethodID s_updateHudInfo;
    jmethodID s_showHudLogo;
    jmethodID s_hideHudLogo;

    jmethodID s_showNotification;

    jmethodID s_updateSpeedInfo;
    jmethodID s_showSpeed;
    jmethodID s_hideSpeed;
    // Shop bridge (static Java helper)
    jclass    m_shopBridgeClass = nullptr;
    jmethodID m_shopShow = nullptr; // static: show(Activity,int)
    jmethodID m_shopHide = nullptr; // static: hide(Activity)
    jmethodID m_shopUpdateData = nullptr; // static: updateShopData(Activity,int,int,int,int[])
    jmethodID m_shopOnResult = nullptr;   // static: onShopResult(Activity,int,int)

    // Car showroom bridge (static Java helper)
    jclass    m_carShowroomBridgeClass = nullptr;
    jmethodID m_carShowroomShow = nullptr;
    jmethodID m_carShowroomHide = nullptr;
    jmethodID m_carShowroomUpdateData = nullptr;
    jmethodID m_carShowroomUpdateSelection = nullptr;
    jmethodID m_carShowroomBuyResult = nullptr;
    jmethodID m_carShowroomTestResult = nullptr;

    // Calendar bridge (static Java helper)
    jclass    m_calendarBridgeClass = nullptr;
    jmethodID m_calendarShow = nullptr;
    jmethodID m_calendarHide = nullptr;
    jmethodID m_calendarUpdate = nullptr;

    // Spawn bridge (static Java helper)
    jclass    m_spawnBridgeClass = nullptr;
    jmethodID m_spawnShow = nullptr;
    jmethodID m_spawnHide = nullptr;
    jmethodID m_spawnUpdate = nullptr;

    // Notification bridge (static Java helper)
    jclass    m_notificationBridgeClass = nullptr;
    jmethodID m_notificationShow = nullptr;
    jmethodID m_notificationHide = nullptr;
    jmethodID m_notificationUpdate = nullptr;

    // Battle pass bridge (static Java helper)
    jclass    m_battlePassBridgeClass = nullptr;
    jmethodID m_battlePassShow = nullptr;
    jmethodID m_battlePassHide = nullptr;
    jmethodID m_battlePassUpdate = nullptr;

    // Death bridge (static Java helper)
    jclass    m_deathBridgeClass = nullptr;
    jmethodID m_deathShow = nullptr;
    jmethodID m_deathHide = nullptr;
    jmethodID m_deathUpdate = nullptr;

    // Helpers called from netgame
    void UpdateShop247Data(int shopId, int biz, int payType, const int* prices, int pricesCount);
    void OnShop247Result(int ok, int balance);
    void UpdateCarShowroomData(int showroomId, int biz, int payType, int selectedVehicle, int selectedColor,
                               const int* vehicles, int vehiclesCount, const int* colors, int colorsCount);
    void UpdateCarShowroomSelection(int selectedVehicle, int selectedColor, int price, int balance,
                                    int speed, int fuel, int trunk,
                                    const char* name, const char* type, const char* clazz);
    void OnCarShowroomBuyResult(int ok, int balance, const char* message);
    void OnCarShowroomTestResult(int ok, const char* message);
};

void ShowCarShowroomUi();
void HideCarShowroomUi();
void SetCarShowroomUiBalance(int money);
void SelectCarShowroomVehicle(int modelId);
void SelectCarShowroomColor(int colorIndex);
void SetCarShowroomUiType(const char* type, const char* clazz);

extern "C" {
JNIEXPORT void JNICALL Java_com_nvidia_devtech_NvEventQueueActivity_sendCommand(JNIEnv* pEnv, jobject thiz, jbyteArray str);
}