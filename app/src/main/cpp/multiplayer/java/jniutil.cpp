#include "jniutil.h"
#include "game/game.h"
#include "net/netgame.h"

extern CGame *pGame;
extern CNetGame* pNetGame;
extern CJavaWrapper* pJavaWrapper;

CJavaWrapper::CJavaWrapper(JNIEnv *env, jobject activity)
{
    this->activity = env->NewGlobalRef(activity);

    jclass clas = env->GetObjectClass(activity);
    if(!clas)
    {
        FLog("no clas");
        return;
    }

    s_showTab = env->GetMethodID(clas, "showTab", "()V");
    s_hideTab = env->GetMethodID(clas, "hideTab", "()V");
    s_clearTab = env->GetMethodID(clas, "clearTab", "()V");
    s_setTab = env->GetMethodID(clas, "setTab", "(ILjava/lang/String;II)V");

    s_showLoadingScreen = env->GetMethodID(clas, "showLoadingScreen", "()V");
    s_hideLoadingScreen = env->GetMethodID(clas, "hideLoadingScreen", "()V");

    s_setPauseState = env->GetMethodID(clas, "setPauseState", "(Z)V");

    s_ShowDialog = env->GetMethodID(clas, "showDialog", "(II[B[B[B[B)V");

    s_showInputLayout = env->GetMethodID(clas, "showKeyboard", "()V");
    s_hideInputLayout = env->GetMethodID(clas, "hideKeyboard", "()V");

    s_exitGame = env->GetMethodID(clas, "exitGame", "()V");

    s_showEditObject = env->GetMethodID(clas, "showEditObject", "()V");
    s_hideEditObject = env->GetMethodID(clas, "hideEditObject", "()V");

    s_showTabWindow = env->GetMethodID(clas, "showTabWindow", "()V");
    s_setTabStat = env->GetMethodID(clas, "setTabStat", "(ILjava/lang/String;II)V");

    s_updateHudInfo = env->GetMethodID(clas, "updateHudInfo", "(IIIIIIIIIII)V");
    s_showHud = env->GetMethodID(clas, "showHud", "()V");
    s_hideHud = env->GetMethodID(clas, "hideHud", "()V");
    s_showHudLogo = env->GetMethodID(clas, "showHudLogo", "()V");
    s_hideHudLogo = env->GetMethodID(clas, "hideHudLogo", "()V");

    s_updateSpeedInfo = env->GetMethodID(clas, "updateSpeedInfo", "(IIIIIIII)V");
    s_showSpeed = env->GetMethodID(clas, "showSpeed", "()V");
    s_hideSpeed = env->GetMethodID(clas, "hideSpeed", "()V");
    // ---------------- Shop 24/7 bridge ----------------
    jclass sbLocal = env->FindClass("com/brevo/mobile/game/ui/shop/ShopBridge");
    if (sbLocal)
    {
        m_shopBridgeClass = (jclass)env->NewGlobalRef(sbLocal);
        env->DeleteLocalRef(sbLocal);

        m_shopShow = env->GetStaticMethodID(m_shopBridgeClass, "show", "(Landroid/app/Activity;I)V");
        m_shopHide = env->GetStaticMethodID(m_shopBridgeClass, "hide", "(Landroid/app/Activity;)V");
        m_shopUpdateData = env->GetStaticMethodID(m_shopBridgeClass, "updateShopData", "(Landroid/app/Activity;III[I)V");
        m_shopOnResult = env->GetStaticMethodID(m_shopBridgeClass, "onShopResult", "(Landroid/app/Activity;II)V");
    }
    else
    {
        FLog("ShopBridge class not found");
        env->ExceptionClear();
    }

    // ---------------- Calendar bridge ----------------
    jclass cbLocal = env->FindClass("com/brevo/mobile/game/ui/calendar/CalendarBridge");
    if (cbLocal)
    {
        m_calendarBridgeClass = (jclass)env->NewGlobalRef(cbLocal);
        env->DeleteLocalRef(cbLocal);

        m_calendarShow = env->GetStaticMethodID(m_calendarBridgeClass, "show", "(Landroid/app/Activity;III)V");
        m_calendarHide = env->GetStaticMethodID(m_calendarBridgeClass, "hide", "(Landroid/app/Activity;)V");
        m_calendarUpdate = env->GetStaticMethodID(m_calendarBridgeClass, "updateData", "(Landroid/app/Activity;III)V");
    }
    else
    {
        FLog("CalendarBridge class not found");
        env->ExceptionClear();
    }

    // ---------------- Spawn bridge ----------------
    jclass spLocal = env->FindClass("com/brevo/mobile/game/ui/spawn/SpawnBridge");
    if (spLocal)
    {
        m_spawnBridgeClass = (jclass)env->NewGlobalRef(spLocal);
        env->DeleteLocalRef(spLocal);

        m_spawnShow = env->GetStaticMethodID(m_spawnBridgeClass, "show", "(Landroid/app/Activity;I[I[Ljava/lang/String;[Z[Ljava/lang/String;)V");
        m_spawnHide = env->GetStaticMethodID(m_spawnBridgeClass, "hide", "(Landroid/app/Activity;)V");
        m_spawnUpdate = env->GetStaticMethodID(m_spawnBridgeClass, "updateData", "(Landroid/app/Activity;I[I[Ljava/lang/String;[Z[Ljava/lang/String;)V");
    }
    else
    {
        FLog("SpawnBridge class not found");
        env->ExceptionClear();
    }

    // ---------------- Notification bridge ----------------
    jclass nbLocal = env->FindClass("com/brevo/mobile/game/ui/notification/NotificationBridge");
    if (nbLocal)
    {
        m_notificationBridgeClass = (jclass)env->NewGlobalRef(nbLocal);
        env->DeleteLocalRef(nbLocal);

        m_notificationShow = env->GetStaticMethodID(m_notificationBridgeClass, "show", "(Landroid/app/Activity;ILjava/lang/String;I)V");
        m_notificationHide = env->GetStaticMethodID(m_notificationBridgeClass, "hide", "(Landroid/app/Activity;)V");
        m_notificationUpdate = env->GetStaticMethodID(m_notificationBridgeClass, "updateData", "(Landroid/app/Activity;ILjava/lang/String;I)V");
    }
    else
    {
        FLog("NotificationBridge class not found");
        env->ExceptionClear();
    }

    // ---------------- Battle Pass bridge ----------------
    jclass bpLocal = env->FindClass("com/brevo/mobile/game/ui/battlepass/BattlePassBridge");
    if (bpLocal)
    {
        m_battlePassBridgeClass = (jclass)env->NewGlobalRef(bpLocal);
        env->DeleteLocalRef(bpLocal);

        m_battlePassShow = env->GetStaticMethodID(m_battlePassBridgeClass, "show", "(Landroid/app/Activity;Ljava/lang/String;)V");
        m_battlePassHide = env->GetStaticMethodID(m_battlePassBridgeClass, "hide", "(Landroid/app/Activity;)V");
        m_battlePassUpdate = env->GetStaticMethodID(m_battlePassBridgeClass, "updateData", "(Landroid/app/Activity;Ljava/lang/String;)V");
    }
    else
    {
        FLog("BattlePassBridge class not found");
        env->ExceptionClear();
    }

    // ---------------- Death bridge ----------------
    jclass dbLocal = env->FindClass("com/brevo/mobile/game/ui/death/DeathBridge");
    if (dbLocal)
    {
        m_deathBridgeClass = (jclass)env->NewGlobalRef(dbLocal);
        env->DeleteLocalRef(dbLocal);

        m_deathShow = env->GetStaticMethodID(m_deathBridgeClass, "show", "(Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;IIIIIII)V");
        m_deathHide = env->GetStaticMethodID(m_deathBridgeClass, "hide", "(Landroid/app/Activity;)V");
        m_deathUpdate = env->GetStaticMethodID(m_deathBridgeClass, "updateData", "(Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;IIIIIII)V");
    }
    else
    {
        FLog("DeathBridge class not found");
        env->ExceptionClear();
    }

    env->DeleteLocalRef(clas);
}


jstring CJavaWrapper::NewStringCp1251(JNIEnv *env, const char *str)
{
    if(!str) return env->NewStringUTF("");

    int len = strlen(str);
    jbyteArray bytes = env->NewByteArray(len);
    env->SetByteArrayRegion(bytes, 0, len, (const jbyte*)str);

    jstring charsetName = env->NewStringUTF("Cp1251");
    jclass stringClass = env->FindClass("java/lang/String");
    jmethodID methodId = env->GetMethodID(stringClass, "<init>", "([BLjava/lang/String;)V");

    jstring result = (jstring)env->NewObject(stringClass, methodId, bytes, charsetName);

    env->DeleteLocalRef(bytes);
    env->DeleteLocalRef(charsetName);
    return result;
}
void CJavaWrapper::ShowKeyboard()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_showInputLayout);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::UpdateHudInfo(int health, int armour, int weaponid, int ammo, int ammoinclip,
                                 int money, int wanted, int eat, int drink, int bankMoney, int playerid)
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }

    env->CallVoidMethod(this->activity, this->s_updateHudInfo,
                        health, armour, weaponid, ammo, ammoinclip,
                        money, wanted, eat, drink, bankMoney, playerid);
}

void CJavaWrapper::ShowHud()
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }
    env->CallVoidMethod(this->activity, this->s_showHud);
}

void CJavaWrapper::HideHud()
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }
    env->CallVoidMethod(this->activity, this->s_hideHud);
}

void CJavaWrapper::ShowHudLogo()
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        Log("No env");
        return;
    }
    env->CallVoidMethod(this->activity, this->s_showHudLogo);
}

void CJavaWrapper::HideHudLogo()
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        Log("No env");
        return;
    }
    env->CallVoidMethod(this->activity, this->s_hideHudLogo);
}

void CJavaWrapper::ShowSpeed()
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        Log("No env");
        return;
    }
    env->CallVoidMethod(this->activity, this->s_showSpeed);
}

void CJavaWrapper::HideSpeed()
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        Log("No env");
        return;
    }
    env->CallVoidMethod(this->activity, this->s_hideSpeed);
}

void CJavaWrapper::UpdateSpeedInfo(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock)
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);;

    if (!env)
    {
        Log("No env");
        return;
    }

    env->CallVoidMethod(this->activity, this->s_updateSpeedInfo, speed, fuel, hp, mileage, engine, light, belt, lock);
}

void CJavaWrapper::SetTabStat(int id, char* name, int score, int ping)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
    {
        LOGI("SetTab: No env");
        return;
    }

    jclass strClass = env->FindClass("java/lang/String");
    jmethodID ctorID = env->GetMethodID(strClass, "<init>", "([BLjava/lang/String;)V");
    jstring encoding = env->NewStringUTF("UTF-8");

    jbyteArray bytes = env->NewByteArray(strlen(name));
    env->SetByteArrayRegion(bytes, 0, strlen(name), reinterpret_cast<const jbyte*>(name));
    jstring jname = (jstring)env->NewObject(strClass, ctorID, bytes, encoding);

    env->CallVoidMethod(activity, s_setTabStat, id, jname, score, ping);

    EXCEPTION_CHECK(env);

    env->DeleteLocalRef(bytes);
    env->DeleteLocalRef(jname);
    env->DeleteLocalRef(encoding);
    env->DeleteLocalRef(strClass);
}

void CJavaWrapper::ShowTabWindow()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
    {
        LOGI("ShowTab: No env");
        return;
    }

    env->CallVoidMethod(activity, s_showTabWindow);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideKeyboard()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_hideInputLayout);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::ShowLoadingScreen()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_showLoadingScreen);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::HideLoadingScreen()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_hideLoadingScreen);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::SetPauseState(bool pause)
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_setPauseState, pause);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::SetTab(int id, char* names, int score, int pings)
{
    JNIEnv* global_env;
    javaVM->GetEnv((void**)&global_env, JNI_VERSION_1_6);

    if (!global_env)
    {
        LOGI("No env");
        return;
    }

    jclass strClass = global_env->FindClass("java/lang/String");
    jmethodID ctorID = global_env->GetMethodID(strClass, "<init>", "([BLjava/lang/String;)V");
    jstring encoding = global_env->NewStringUTF("UTF-8");

    jbyteArray bytes = global_env->NewByteArray(strlen(names));
    global_env->SetByteArrayRegion(bytes, 0, strlen(names), (jbyte*)names);
    jstring str1 = (jstring)global_env->NewObject(strClass, ctorID, bytes, encoding);

    global_env->CallVoidMethod(activity, s_setTab, id, str1, score, pings);

    EXCEPTION_CHECK(global_env);
}

void CJavaWrapper::ShowTab()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_showTab);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::HideTab()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_hideTab);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::ClearTab()
{
    JNIEnv* p;
    javaVM->GetEnv((void**)&p, JNI_VERSION_1_6);
    p->CallVoidMethod(activity, s_clearTab);
    EXCEPTION_CHECK(p);
}

void CJavaWrapper::ShowDialog(int dialogStyle, int dialogID, char* title, char* text, char* button1, char* button2)
{
    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }

    std::string sTitle(title);
    std::string sText(text);
    std::string sButton1(button1);
    std::string sButton2(button2);

    jbyteArray jstrTitle = as_byte_array((unsigned char*)sTitle.c_str(), sTitle.length());
    jbyteArray jstrText = as_byte_array((unsigned char*)sText.c_str(), sText.length());
    jbyteArray jstrButton1 = as_byte_array((unsigned char*)sButton1.c_str(), sButton1.length());
    jbyteArray jstrButton2 = as_byte_array((unsigned char*)sButton2.c_str(), sButton2.length());

    env->CallVoidMethod(activity, s_ShowDialog, dialogID, dialogStyle, jstrTitle, jstrText, jstrButton1, jstrButton2);

    EXCEPTION_CHECK(env);
}

void CJavaWrapper::exitGame() {

    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }

    env->CallVoidMethod(this->activity, this->s_exitGame);
}

void CJavaWrapper::ShowEditObject() {

    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }

    env->CallVoidMethod(this->activity, this->s_showEditObject);
}

void CJavaWrapper::HideEditObject() {

    JNIEnv* env;
    javaVM->GetEnv((void**)&env, JNI_VERSION_1_6);

    if (!env)
    {
        FLog("No env");
        return;
    }

    env->CallVoidMethod(this->activity, this->s_hideEditObject);
}



static jclass g_showroomActivityClass = nullptr;
static jmethodID g_showCarShowroomUi = nullptr;
static jmethodID g_hideCarShowroomUi = nullptr;
static jmethodID g_setCarShowroomUiBalance = nullptr;
static jmethodID g_selectCarShowroomUiVehicle = nullptr;
static jmethodID g_selectCarShowroomUiColor = nullptr;
static jmethodID g_setCarShowroomUiType = nullptr;

static bool EnsureShowroomJavaBindings(JNIEnv* env)
{
    if (env->ExceptionCheck())
        env->ExceptionClear();

    if (!pJavaWrapper || !pJavaWrapper->activity)
    {
        FLog("EnsureShowroomJavaBindings: activity is null");
        return false;
    }

    if (g_showroomActivityClass && g_showCarShowroomUi && g_hideCarShowroomUi &&
        g_setCarShowroomUiBalance && g_selectCarShowroomUiVehicle && g_selectCarShowroomUiColor && g_setCarShowroomUiType)
        return true;

    jclass local = env->GetObjectClass(pJavaWrapper->activity);
    if (!local)
    {
        FLog("EnsureShowroomJavaBindings: GetObjectClass(activity) failed");
        if (env->ExceptionCheck()) env->ExceptionClear();
        return false;
    }

    if (g_showroomActivityClass)
    {
        env->DeleteGlobalRef(g_showroomActivityClass);
        g_showroomActivityClass = nullptr;
    }
    g_showroomActivityClass = (jclass)env->NewGlobalRef(local);
    env->DeleteLocalRef(local);

    g_showCarShowroomUi = env->GetMethodID(g_showroomActivityClass, "showCarShowroom", "()V");
    g_hideCarShowroomUi = env->GetMethodID(g_showroomActivityClass, "hideCarShowroom", "()V");
    g_setCarShowroomUiBalance = env->GetMethodID(g_showroomActivityClass, "setCarShowroomBalance", "(J)V");
    g_selectCarShowroomUiVehicle = env->GetMethodID(g_showroomActivityClass, "selectCarShowroomVehicle", "(I)V");
    g_selectCarShowroomUiColor = env->GetMethodID(g_showroomActivityClass, "selectCarShowroomColor", "(I)V");
    g_setCarShowroomUiType = env->GetMethodID(g_showroomActivityClass, "setCarShowroomType", "(Ljava/lang/String;Ljava/lang/String;)V");

    if (!g_showCarShowroomUi || !g_hideCarShowroomUi || !g_setCarShowroomUiBalance ||
        !g_selectCarShowroomUiVehicle || !g_selectCarShowroomUiColor || !g_setCarShowroomUiType)
    {
        FLog("EnsureShowroomJavaBindings: one or more instance method ids not found");
        if (env->ExceptionCheck()) env->ExceptionClear();
        return false;
    }

    return true;
}


void ShowCarShowroomUi()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!EnsureShowroomJavaBindings(env))
        return;
    env->CallVoidMethod(pJavaWrapper->activity, g_showCarShowroomUi);
    EXCEPTION_CHECK(env);
}

void HideCarShowroomUi()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!EnsureShowroomJavaBindings(env))
        return;
    env->CallVoidMethod(pJavaWrapper->activity, g_hideCarShowroomUi);
    EXCEPTION_CHECK(env);
}

void SetCarShowroomUiBalance(int money)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!EnsureShowroomJavaBindings(env))
        return;
    env->CallVoidMethod(pJavaWrapper->activity, g_setCarShowroomUiBalance, (jlong)money);
    EXCEPTION_CHECK(env);
}

void SelectCarShowroomVehicle(int modelId)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!EnsureShowroomJavaBindings(env))
        return;
    env->CallVoidMethod(pJavaWrapper->activity, g_selectCarShowroomUiVehicle, (jint)modelId);
    EXCEPTION_CHECK(env);
}

void SelectCarShowroomColor(int colorIndex)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!EnsureShowroomJavaBindings(env))
        return;
    env->CallVoidMethod(pJavaWrapper->activity, g_selectCarShowroomUiColor, (jint)colorIndex);
    EXCEPTION_CHECK(env);
}

static jstring NewStringCp1251(JNIEnv* env, const char* src)
{
    if (!env) return nullptr;
    if (!src) return env->NewStringUTF("");

    static jclass stringClass = nullptr;
    static jmethodID ctor = nullptr;
    if (!stringClass)
    {
        jclass local = env->FindClass("java/lang/String");
        if (!local)
        {
            env->ExceptionClear();
            return env->NewStringUTF("");
        }
        stringClass = (jclass)env->NewGlobalRef(local);
        env->DeleteLocalRef(local);
        ctor = env->GetMethodID(stringClass, "<init>", "([BLjava/lang/String;)V");
        if (!ctor)
        {
            env->ExceptionClear();
            return env->NewStringUTF("");
        }
    }

    size_t len = strlen(src);
    jbyteArray bytes = env->NewByteArray((jsize)len);
    if (!bytes) return env->NewStringUTF("");
    env->SetByteArrayRegion(bytes, 0, (jsize)len, reinterpret_cast<const jbyte*>(src));

    jstring charset = env->NewStringUTF("windows-1251");
    jstring result = (jstring)env->NewObject(stringClass, ctor, bytes, charset);

    env->DeleteLocalRef(bytes);
    env->DeleteLocalRef(charset);

    if (env->ExceptionCheck())
    {
        env->ExceptionClear();
        return env->NewStringUTF("");
    }

    return result;
}

void SetCarShowroomUiType(const char* type, const char* clazz)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!EnsureShowroomJavaBindings(env))
        return;

    jstring jtype = NewStringCp1251(env, type ? type : "");
    jstring jclazz = NewStringCp1251(env, clazz ? clazz : "");
    env->CallVoidMethod(pJavaWrapper->activity, g_setCarShowroomUiType, jtype, jclazz);
    env->DeleteLocalRef(jtype);
    env->DeleteLocalRef(jclazz);
    EXCEPTION_CHECK(env);
}

// -------------------- Car showroom UI --------------------

void CJavaWrapper::ShowCarShowroom(int balance)
{
    ShowCarShowroomUi();
    SetCarShowroomUiBalance(balance);
}

void CJavaWrapper::HideCarShowroom()
{
    HideCarShowroomUi();
}

void CJavaWrapper::UpdateCarShowroomData(int showroomId, int biz, int payType, int selectedVehicle, int selectedColor,
                                         const int* vehicles, int vehiclesCount, const int* colors, int colorsCount)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!m_carShowroomBridgeClass || !m_carShowroomUpdateData)
        return;
    jintArray vehiclesArr = env->NewIntArray((vehicles && vehiclesCount > 0) ? vehiclesCount : 0);
    if (vehiclesArr && vehicles && vehiclesCount > 0)
        env->SetIntArrayRegion(vehiclesArr, 0, vehiclesCount, reinterpret_cast<const jint*>(vehicles));
    jintArray colorsArr = env->NewIntArray((colors && colorsCount > 0) ? colorsCount : 0);
    if (colorsArr && colors && colorsCount > 0)
        env->SetIntArrayRegion(colorsArr, 0, colorsCount, reinterpret_cast<const jint*>(colors));
    env->CallStaticVoidMethod(m_carShowroomBridgeClass, m_carShowroomUpdateData,
                              activity, (jint)showroomId, (jint)biz, (jint)payType,
                              (jint)selectedVehicle, (jint)selectedColor, vehiclesArr, colorsArr);
    if (vehiclesArr) env->DeleteLocalRef(vehiclesArr);
    if (colorsArr) env->DeleteLocalRef(colorsArr);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdateCarShowroomSelection(int selectedVehicle, int selectedColor, int price, int balance,
                                              int speed, int fuel, int trunk,
                                              const char* name, const char* type, const char* clazz)
{
    (void)selectedColor;
    (void)price;
    (void)speed;
    (void)fuel;
    (void)trunk;
    (void)name;
    SelectCarShowroomVehicle(selectedVehicle);
    SetCarShowroomUiBalance(balance);
    SetCarShowroomUiType(type, clazz);
}

void CJavaWrapper::OnCarShowroomBuyResult(int ok, int balance, const char* message)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!m_carShowroomBridgeClass || !m_carShowroomBuyResult)
        return;
    jstring jmsg = env->NewStringUTF(message ? message : "");
    env->CallStaticVoidMethod(m_carShowroomBridgeClass, m_carShowroomBuyResult, activity, (jint)ok, (jint)balance, jmsg);
    env->DeleteLocalRef(jmsg);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::OnCarShowroomTestResult(int ok, const char* message)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return;
    if (!m_carShowroomBridgeClass || !m_carShowroomTestResult)
        return;
    jstring jmsg = env->NewStringUTF(message ? message : "");
    env->CallStaticVoidMethod(m_carShowroomBridgeClass, m_carShowroomTestResult, activity, (jint)ok, jmsg);
    env->DeleteLocalRef(jmsg);
    EXCEPTION_CHECK(env);
}


extern "C" JNIEXPORT void JNICALL Java_com_nvidia_devtech_NvEventQueueActivity_sendCommand(JNIEnv* pEnv, jobject thiz, jbyteArray str)
{
    jboolean isCopy = true;

    jbyte* pMsg = pEnv->GetByteArrayElements(str, &isCopy);
    jsize length = pEnv->GetArrayLength(str);

    std::string szStr((char*)pMsg, length);

    if (pJavaWrapper)
    {
        if (szStr == "/deathtest")
        {
            pJavaWrapper->ShowDeathScreen(
                    "YOU LOST CONSCIOUSNESS",
                    "Text",
                    "Debug Killer[999]",
                    "Desert Eagle",
                    "Murder",
                    1, 0, 0,
                    1, 0, 1, 0
            );
            pEnv->ReleaseByteArrayElements(str, pMsg, JNI_ABORT);
            return;
        }
        if (szStr == "/deathhide")
        {
            pJavaWrapper->HideDeathScreen();
            pEnv->ReleaseByteArrayElements(str, pMsg, JNI_ABORT);
            return;
        }
    }

    if(pNetGame) {
        pNetGame->SendChatCommand((char*)szStr.c_str());
    }

    pEnv->ReleaseByteArrayElements(str, pMsg, JNI_ABORT);
}


// -------------------- Shop 24/7 UI --------------------

void CJavaWrapper::ShowShop247(int balance)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
    {
        FLog("ShowShop247: No env");
        return;
    }
    if (!m_shopBridgeClass || !m_shopShow)
    {
        FLog("ShowShop247: bridge not initialized");
        return;
    }

    env->CallStaticVoidMethod(m_shopBridgeClass, m_shopShow, activity, (jint)balance);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideShop247()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
    {
        FLog("HideShop247: No env");
        return;
    }
    if (!m_shopBridgeClass || !m_shopHide)
    {
        FLog("HideShop247: bridge not initialized");
        return;
    }

    env->CallStaticVoidMethod(m_shopBridgeClass, m_shopHide, activity);
    EXCEPTION_CHECK(env);
}


void CJavaWrapper::UpdateShop247Data(int shopId, int biz, int payType, const int* prices, int pricesCount)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
    {
        FLog("UpdateShop247Data: No env");
        return;
    }
    if (!m_shopBridgeClass || !m_shopUpdateData)
    {
        FLog("UpdateShop247Data: bridge not initialized");
        return;
    }

    jsize len = (prices && pricesCount > 0) ? (jsize)pricesCount : 0;
    jintArray arr = env->NewIntArray(len);
    if (arr && prices && pricesCount > 0)
        env->SetIntArrayRegion(arr, 0, len, reinterpret_cast<const jint*>(prices));

    env->CallStaticVoidMethod(m_shopBridgeClass, m_shopUpdateData, activity,
                              (jint)shopId, (jint)biz, (jint)payType, arr);
    if (arr) env->DeleteLocalRef(arr);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::OnShop247Result(int ok, int balance)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
    {
        FLog("OnShop247Result: No env");
        return;
    }
    if (!m_shopBridgeClass || !m_shopOnResult)
    {
        FLog("OnShop247Result: bridge not initialized");
        return;
    }

    env->CallStaticVoidMethod(m_shopBridgeClass, m_shopOnResult, activity, (jint)ok, (jint)balance);
    EXCEPTION_CHECK(env);
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_shop_ShopBridge_nativeSendShopBuy(JNIEnv* env, jclass clazz, jint shopId, jint biz, jint slot, jint count)
{
    FLog("JNI nativeSendShopBuy: shopId=%d biz=%d slot=%d count=%d", (int)shopId, (int)biz, (int)slot, (int)count);
    if (pNetGame)
        pNetGame->SendCustomShopBuy((uint16_t)shopId, (int16_t)biz, (uint16_t)slot, (uint16_t)count);
    else
        FLog("JNI nativeSendShopBuy: pNetGame == nullptr");
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_shop_ShopBridge_nativeSendShopHide(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendShopHide");
    if (pNetGame)
        pNetGame->SendCustomShopHide();
    else
        FLog("JNI nativeSendShopHide: pNetGame == nullptr");
}


static jintArray BuildJavaIntArray(JNIEnv* env, const std::vector<int>& values)
{
    if (!env) return nullptr;

    jsize len = (jsize)values.size();
    jintArray arr = env->NewIntArray(len);
    if (!arr || values.empty())
        return arr;

    env->SetIntArrayRegion(arr, 0, len, reinterpret_cast<const jint*>(values.data()));
    return arr;
}

static jobjectArray BuildJavaStringArrayCp1251(JNIEnv* env, CJavaWrapper* wrapper, const std::vector<std::string>& values)
{
    if (!env || !wrapper) return nullptr;

    jclass stringClass = env->FindClass("java/lang/String");
    if (!stringClass)
    {
        env->ExceptionClear();
        return nullptr;
    }

    jsize len = (jsize)values.size();
    jstring empty = env->NewStringUTF("");
    jobjectArray arr = env->NewObjectArray(len, stringClass, empty);
    env->DeleteLocalRef(empty);
    if (!arr)
    {
        env->DeleteLocalRef(stringClass);
        return nullptr;
    }

    for (jsize i = 0; i < len; ++i)
    {
        jstring item = wrapper->NewStringCp1251(env, values[(size_t)i].c_str());
        env->SetObjectArrayElement(arr, i, item);
        env->DeleteLocalRef(item);
    }

    env->DeleteLocalRef(stringClass);
    return arr;
}

static jbooleanArray BuildJavaBoolArray(JNIEnv* env, const std::vector<bool>& values)
{
    if (!env)
        return nullptr;

    jsize len = (jsize)values.size();
    jbooleanArray arr = env->NewBooleanArray(len);
    if (!arr)
        return nullptr;

    std::vector<jboolean> tmp;
    tmp.reserve(values.size());
    for (bool value : values)
        tmp.push_back(value ? JNI_TRUE : JNI_FALSE);

    if (len > 0)
        env->SetBooleanArrayRegion(arr, 0, len, tmp.data());

    return arr;
}

void CJavaWrapper::ShowSpawnSelection(int selectedSpawnId, const std::vector<int>& spawnIds, const std::vector<std::string>& titles, const std::vector<bool>& availability, const std::vector<std::string>& reasons)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_spawnBridgeClass || !m_spawnShow) return;

    jintArray ids = BuildJavaIntArray(env, spawnIds);
    jobjectArray jtitles = BuildJavaStringArrayCp1251(env, this, titles);
    jbooleanArray javailability = BuildJavaBoolArray(env, availability);
    jobjectArray jreasons = BuildJavaStringArrayCp1251(env, this, reasons);

    env->CallStaticVoidMethod(m_spawnBridgeClass, m_spawnShow, activity, (jint)selectedSpawnId, ids, jtitles, javailability, jreasons);

    if (ids) env->DeleteLocalRef(ids);
    if (jtitles) env->DeleteLocalRef(jtitles);
    if (javailability) env->DeleteLocalRef(javailability);
    if (jreasons) env->DeleteLocalRef(jreasons);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideSpawnSelection()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_spawnBridgeClass || !m_spawnHide) return;

    env->CallStaticVoidMethod(m_spawnBridgeClass, m_spawnHide, activity);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdateSpawnSelection(int selectedSpawnId, const std::vector<int>& spawnIds, const std::vector<std::string>& titles, const std::vector<bool>& availability, const std::vector<std::string>& reasons)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_spawnBridgeClass || !m_spawnUpdate) return;

    jintArray ids = BuildJavaIntArray(env, spawnIds);
    jobjectArray jtitles = BuildJavaStringArrayCp1251(env, this, titles);
    jbooleanArray javailability = BuildJavaBoolArray(env, availability);
    jobjectArray jreasons = BuildJavaStringArrayCp1251(env, this, reasons);

    env->CallStaticVoidMethod(m_spawnBridgeClass, m_spawnUpdate, activity, (jint)selectedSpawnId, ids, jtitles, javailability, jreasons);

    if (ids) env->DeleteLocalRef(ids);
    if (jtitles) env->DeleteLocalRef(jtitles);
    if (javailability) env->DeleteLocalRef(javailability);
    if (jreasons) env->DeleteLocalRef(jreasons);
    EXCEPTION_CHECK(env);
}


// -------------------- Calendar UI --------------------

void CJavaWrapper::ShowCalendar(int hours, int day, int canTake)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_calendarBridgeClass || !m_calendarShow) return;

    env->CallStaticVoidMethod(m_calendarBridgeClass, m_calendarShow, activity, (jint)hours, (jint)day, (jint)canTake);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideCalendar()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_calendarBridgeClass || !m_calendarHide) return;

    env->CallStaticVoidMethod(m_calendarBridgeClass, m_calendarHide, activity);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdateCalendar(int hours, int day, int canTake)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_calendarBridgeClass || !m_calendarUpdate) return;

    env->CallStaticVoidMethod(m_calendarBridgeClass, m_calendarUpdate, activity, (jint)hours, (jint)day, (jint)canTake);
    EXCEPTION_CHECK(env);
}



void CJavaWrapper::ShowPremiumNotification(int type, const char* text, int durationMs)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_notificationBridgeClass || !m_notificationShow) return;

    jstring jtext = NewStringCp1251(env, text ? text : "");
    env->CallStaticVoidMethod(m_notificationBridgeClass, m_notificationShow, activity, (jint)type, jtext, (jint)durationMs);
    env->DeleteLocalRef(jtext);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HidePremiumNotification()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_notificationBridgeClass || !m_notificationHide) return;

    env->CallStaticVoidMethod(m_notificationBridgeClass, m_notificationHide, activity);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdatePremiumNotification(int type, const char* text, int durationMs)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_notificationBridgeClass || !m_notificationUpdate) return;

    jstring jtext = NewStringCp1251(env, text ? text : "");
    env->CallStaticVoidMethod(m_notificationBridgeClass, m_notificationUpdate, activity, (jint)type, jtext, (jint)durationMs);
    env->DeleteLocalRef(jtext);
    EXCEPTION_CHECK(env);
}



void CJavaWrapper::ShowBattlePass(const char* json)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_battlePassBridgeClass || !m_battlePassShow) return;

    jstring jjson = NewStringCp1251(env, json ? json : "{}");
    env->CallStaticVoidMethod(m_battlePassBridgeClass, m_battlePassShow, activity, jjson);
    env->DeleteLocalRef(jjson);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideBattlePass()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_battlePassBridgeClass || !m_battlePassHide) return;

    env->CallStaticVoidMethod(m_battlePassBridgeClass, m_battlePassHide, activity);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdateBattlePass(const char* json)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_battlePassBridgeClass || !m_battlePassUpdate) return;

    jstring jjson = NewStringCp1251(env, json ? json : "{}");
    env->CallStaticVoidMethod(m_battlePassBridgeClass, m_battlePassUpdate, activity, jjson);
    env->DeleteLocalRef(jjson);
    EXCEPTION_CHECK(env);
}


void CJavaWrapper::ShowDeathScreen(const char* title, const char* description, const char* killer, const char* weapon, const char* reason,
                                   int canCallMedic, int medicCalled, int medicWait, int canHospital, int hospitalWait,
                                   int canSkipWait, int skipUsed)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_deathBridgeClass || !m_deathShow) return;

    jstring jtitle = NewStringCp1251(env, title ? title : "");
    jstring jdesc = NewStringCp1251(env, description ? description : "");
    jstring jkiller = NewStringCp1251(env, killer ? killer : "");
    jstring jweapon = NewStringCp1251(env, weapon ? weapon : "");
    jstring jreason = NewStringCp1251(env, reason ? reason : "");

    env->CallStaticVoidMethod(m_deathBridgeClass, m_deathShow, activity,
                              jtitle, jdesc, jkiller, jweapon, jreason,
                              (jint)canCallMedic, (jint)medicCalled, (jint)medicWait,
                              (jint)canHospital, (jint)hospitalWait,
                              (jint)canSkipWait, (jint)skipUsed);

    env->DeleteLocalRef(jtitle);
    env->DeleteLocalRef(jdesc);
    env->DeleteLocalRef(jkiller);
    env->DeleteLocalRef(jweapon);
    env->DeleteLocalRef(jreason);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideDeathScreen()
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_deathBridgeClass || !m_deathHide) return;

    env->CallStaticVoidMethod(m_deathBridgeClass, m_deathHide, activity);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdateDeathScreen(const char* title, const char* description, const char* killer, const char* weapon, const char* reason,
                                     int canCallMedic, int medicCalled, int medicWait, int canHospital, int hospitalWait,
                                     int canSkipWait, int skipUsed)
{
    JNIEnv* env = nullptr;
    if (javaVM->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env) return;
    if (!m_deathBridgeClass || !m_deathUpdate) return;

    jstring jtitle = NewStringCp1251(env, title ? title : "");
    jstring jdesc = NewStringCp1251(env, description ? description : "");
    jstring jkiller = NewStringCp1251(env, killer ? killer : "");
    jstring jweapon = NewStringCp1251(env, weapon ? weapon : "");
    jstring jreason = NewStringCp1251(env, reason ? reason : "");

    env->CallStaticVoidMethod(m_deathBridgeClass, m_deathUpdate, activity,
                              jtitle, jdesc, jkiller, jweapon, jreason,
                              (jint)canCallMedic, (jint)medicCalled, (jint)medicWait,
                              (jint)canHospital, (jint)hospitalWait,
                              (jint)canSkipWait, (jint)skipUsed);

    env->DeleteLocalRef(jtitle);
    env->DeleteLocalRef(jdesc);
    env->DeleteLocalRef(jkiller);
    env->DeleteLocalRef(jweapon);
    env->DeleteLocalRef(jreason);
    EXCEPTION_CHECK(env);
}


// -------------------- JNI Callbacks Death screen --------------------
extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_death_DeathBridge_nativeSendDeathCallMedic(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendDeathCallMedic");
    if (pNetGame) pNetGame->SendCustomDeathCallMedic();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_death_DeathBridge_nativeSendDeathToHospital(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendDeathToHospital");
    if (pNetGame) pNetGame->SendCustomDeathToHospital();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_death_DeathBridge_nativeSendDeathSkipWait(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendDeathSkipWait");
    if (pNetGame) pNetGame->SendCustomDeathSkipWait();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_death_DeathBridge_nativeSendDeathHide(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendDeathHide");
    if (pNetGame) pNetGame->SendCustomDeathHide();
}


// -------------------- JNI Callbacks Calendar --------------------
extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_calendar_CalendarBridge_nativeSendCalendarTake(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendCalendarTake");
    if (pNetGame) pNetGame->SendCustomCalendarTake();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_calendar_CalendarBridge_nativeSendCalendarHide(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendCalendarHide");
    if (pNetGame) pNetGame->SendCustomCalendarHide();
}



// -------------------- JNI Callbacks Spawn selection --------------------
extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_spawn_SpawnBridge_nativeSendSpawnSelect(JNIEnv* env, jclass clazz, jint spawnId)
{
    FLog("JNI nativeSendSpawnSelect: spawnId=%d", (int)spawnId);
    if (pNetGame) pNetGame->SendCustomSpawnSelect((int)spawnId);
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_spawn_SpawnBridge_nativeSendSpawnHide(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendSpawnHide");
    if (pNetGame) pNetGame->SendCustomSpawnHide();
}


// -------------------- JNI Callbacks Battle Pass --------------------
extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassClaimReward(JNIEnv* env, jclass clazz, jint level, jint premium)
{
    FLog("JNI nativeSendBattlePassClaimReward: level=%d premium=%d", (int)level, (int)premium);
    if (pNetGame) pNetGame->SendCustomBattlePassClaimReward((int)level, (int)premium);
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassBuyPremium(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendBattlePassBuyPremium");
    if (pNetGame) pNetGame->SendCustomBattlePassBuyPremium();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassBuyLevel(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendBattlePassBuyLevel");
    if (pNetGame) pNetGame->SendCustomBattlePassBuyLevel();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassOpenTasks(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendBattlePassOpenTasks");
    if (pNetGame) pNetGame->SendCustomBattlePassOpenTasks();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassOpenMain(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendBattlePassOpenMain");
    if (pNetGame) pNetGame->SendCustomBattlePassOpenMain();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassOpenBuy(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendBattlePassOpenBuy");
    if (pNetGame) pNetGame->SendCustomBattlePassOpenBuy();
}

extern "C" JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_battlepass_BattlePassBridge_nativeSendBattlePassHide(JNIEnv* env, jclass clazz)
{
    FLog("JNI nativeSendBattlePassHide");
    if (pNetGame) pNetGame->SendCustomBattlePassHide();
}


#define LOG_TAG "CarShowroomJNI"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)

static void SendCarShowroomRpc_OnlySub(uint8_t subId)
{
    if (!pNetGame) {
        LOGD("SendCarShowroomRpc_OnlySub: net not ready");
        return;
    }

    switch (subId)
    {
        case RPC_CAR_SHOWROOM_HIDE:
            pNetGame->SendCustomShowroomHide();
            break;
        default:
            LOGD("SendCarShowroomRpc_OnlySub: unsupported subId=%u", (unsigned)subId);
            break;
    }
}

static void SendCarShowroomRpc_Model(uint8_t subId, int modelId)
{
    if (!pNetGame) {
        LOGD("SendCarShowroomRpc_Model: net not ready");
        return;
    }

    switch (subId)
    {
        case RPC_CAR_SHOWROOM_SELECT_VEH:
            pNetGame->SendCustomShowroomSelectVehicle(modelId);
            break;
        default:
            LOGD("SendCarShowroomRpc_Model: unsupported subId=%u", (unsigned)subId);
            break;
    }
}

static void SendCarShowroomRpc_ModelColor(uint8_t subId, int modelId, int colorIndex)
{
    if (!pNetGame) {
        LOGD("SendCarShowroomRpc_ModelColor: net not ready");
        return;
    }

    switch (subId)
    {
        case RPC_CAR_SHOWROOM_SELECT_CLR:
            pNetGame->SendCustomShowroomSelectColor(modelId, colorIndex);
            break;
        case RPC_CAR_SHOWROOM_BUY:
            pNetGame->SendCustomShowroomBuy(modelId, colorIndex);
            break;
        case RPC_CAR_SHOWROOM_TESTDRIVE:
            pNetGame->SendCustomShowroomTestDrive(modelId, colorIndex);
            break;
        default:
            LOGD("SendCarShowroomRpc_ModelColor: unsupported subId=%u", (unsigned)subId);
            break;
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_showroom_CarShowroomDialog_nativeOnVehicleSelected(JNIEnv* env, jclass clazz, jint modelId) {
    LOGD("nativeOnVehicleSelected modelId=%d", modelId);
    SendCarShowroomRpc_Model(RPC_CAR_SHOWROOM_SELECT_VEH, modelId);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_showroom_CarShowroomDialog_nativeOnColorSelected(JNIEnv* env, jclass clazz, jint modelId, jint colorIndex) {
    LOGD("nativeOnColorSelected modelId=%d colorIndex=%d", modelId, colorIndex);
    SendCarShowroomRpc_ModelColor(RPC_CAR_SHOWROOM_SELECT_CLR, modelId, colorIndex);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_showroom_CarShowroomDialog_nativeOnBuy(JNIEnv* env, jclass clazz, jint modelId, jint colorIndex) {
    LOGD("nativeOnBuy modelId=%d colorIndex=%d", modelId, colorIndex);
    SendCarShowroomRpc_ModelColor(RPC_CAR_SHOWROOM_BUY, modelId, colorIndex);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_showroom_CarShowroomDialog_nativeOnTestDrive(JNIEnv* env, jclass clazz, jint modelId, jint colorIndex) {
    LOGD("nativeOnTestDrive modelId=%d colorIndex=%d", modelId, colorIndex);
    SendCarShowroomRpc_ModelColor(RPC_CAR_SHOWROOM_TESTDRIVE, modelId, colorIndex);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_showroom_CarShowroomDialog_nativeOnExit(JNIEnv* env, jclass clazz) {
    LOGD("nativeOnExit");
    SendCarShowroomRpc_OnlySub(RPC_CAR_SHOWROOM_HIDE);
}