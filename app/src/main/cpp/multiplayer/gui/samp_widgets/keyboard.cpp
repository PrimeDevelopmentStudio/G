#include "../../main.h"
#include "../gui.h"
#include "../../game/game.h"
#include "../../log.h"
#include "../settings.h"
#include "../java/jniutil.h"

extern CGame* pGame;
extern UI* pUI;
extern CSettings* pSettings;
extern CJavaWrapper* pJavaWrapper;


// ============================================================
// UTF-8 -> Windows-1251 (CP1251) conversion for SA-MP chat.
// Source comment
// ============================================================
static std::string Utf8ToCp1251(const std::string& utf8)
{
    std::string out;
    out.reserve(utf8.size());

    const unsigned char* s = (const unsigned char*)utf8.data();
    size_t i = 0, n = utf8.size();

    auto push_cp = [&](unsigned int cp) {
        if (cp <= 0x7F) { out.push_back((char)cp); return; }

        // ===== Cyrillic (CP1251) =====
// Source comment
        if (cp == 0x0401) { out.push_back((char)0xA8); return; }
        if (cp == 0x0451) { out.push_back((char)0xB8); return; }
// Source comment
        if (cp >= 0x0410 && cp <= 0x044F) {
            out.push_back((char)(cp - 0x0410 + 0xC0));
            return;
        }

        // ===== Common punctuation mappings to CP1251 =====
        // « » №
        if (cp == 0x00AB) { out.push_back((char)0xAB); return; } // «
        if (cp == 0x00BB) { out.push_back((char)0xBB); return; } // »
        if (cp == 0x2116) { out.push_back((char)0xB9); return; } // №

        // “ ” „
        if (cp == 0x201C) { out.push_back((char)0x93); return; } // “
        if (cp == 0x201D) { out.push_back((char)0x94); return; } // ”
        if (cp == 0x201E) { out.push_back((char)0x84); return; } // „

        // — – …
        if (cp == 0x2014) { out.push_back((char)0x97); return; } // —
        if (cp == 0x2013) { out.push_back((char)0x96); return; } // –
        if (cp == 0x2026) { out.push_back((char)0x85); return; } // …

        // •
        if (cp == 0x2022) { out.push_back((char)0x95); return; } // •

        // € (if your font supports)
        if (cp == 0x20AC) { out.push_back((char)0x88); return; } // €

        // Fallback
        out.push_back('?');
    };

    while (i < n) {
        unsigned char c = s[i];

        if (c < 0x80) {
            push_cp(c);
            i++;
            continue;
        }

        // 2-byte
        if ((c & 0xE0) == 0xC0 && (i + 1) < n) {
            unsigned int cp = ((c & 0x1F) << 6) | (s[i + 1] & 0x3F);
            push_cp(cp);
            i += 2;
            continue;
        }

        // 3-byte
        if ((c & 0xF0) == 0xE0 && (i + 2) < n) {
            unsigned int cp = ((c & 0x0F) << 12) | ((s[i + 1] & 0x3F) << 6) | (s[i + 2] & 0x3F);
            push_cp(cp);
            i += 3;
            continue;
        }

        // 4-byte or invalid -> skip
        out.push_back('?');
        i++;
    }

    return out;
}

/* Keyboard */

Keyboard::Keyboard()
{
    m_input = new KeyboardInput();
    this->addChild(m_input);


    m_layoutLowerENG = new KeyboardLayoutLowerENG();
    this->addChild(m_layoutLowerENG);
    m_layoutLowerENG->setPadding(0.0f);
    m_layoutLowerENG->setSpacing(0.0f);
    m_layoutLowerENG->setVisible(false);

    m_layoutUpperENG = new KeyboardLayoutUpperENG();
    this->addChild(m_layoutUpperENG);
    m_layoutUpperENG->setPadding(0.0f);
    m_layoutUpperENG->setSpacing(0.0f);
    m_layoutUpperENG->setVisible(false);

    m_layoutLowerRU = new KeyboardLayoutLowerRU();
    this->addChild(m_layoutLowerRU);
    m_layoutLowerRU->setPadding(0.0f);
    m_layoutLowerRU->setSpacing(0.0f);
    m_layoutLowerRU->setVisible(false);

    m_layoutUpperRU = new KeyboardLayoutUpperRU();
    this->addChild(m_layoutUpperRU);
    m_layoutUpperRU->setPadding(0.0f);
    m_layoutUpperRU->setSpacing(0.0f);
    m_layoutUpperRU->setVisible(false);


    m_layoutNUM = new KeyboardLayoutNUM();
    this->addChild(m_layoutNUM);
    m_layoutNUM->setPadding(0.0f);
    m_layoutNUM->setSpacing(0.0f);
    m_layoutNUM->setVisible(false);

    m_activeLayout = m_layoutLowerENG;
    m_activeLayoutType = KeyboardLayout::Type::ENG_LOWER;
    m_activeLayout->setVisible(true);

    m_history = new KeyboardHistory();
}

void Keyboard::performLayout()
{
    m_input->setFixedSize(ImVec2(width(), UISettings::keyboardRowHeight()));
    m_input->setPosition(ImVec2(0.0f, 0.0f));

    /* ENG */
    m_layoutLowerENG->setFixedSize(ImVec2(width(), height() - m_input->height()+50.0f));
    m_layoutLowerENG->setPosition(ImVec2(0.0f, UISettings::keyboardRowHeight()));
    m_layoutUpperENG->setFixedSize(ImVec2(width(), height() - m_input->height()+50.0f));
    m_layoutUpperENG->setPosition(ImVec2(0.0f, UISettings::keyboardRowHeight()));

    /* RU */
    m_layoutLowerRU->setFixedSize(ImVec2(width(), height() - m_input->height()+50.0f));
    m_layoutLowerRU->setPosition(ImVec2(0.0f, UISettings::keyboardRowHeight()));
    m_layoutUpperRU->setFixedSize(ImVec2(width(), height() - m_input->height()+50.0f));
    m_layoutUpperRU->setPosition(ImVec2(0.0f, UISettings::keyboardRowHeight()));

    /* NUM */
    m_layoutNUM->setFixedSize(ImVec2(width(), height() - m_input->height()+50.0f));
    m_layoutNUM->setPosition(ImVec2(0.0f, UISettings::keyboardRowHeight()));

    Widget::performLayout();
}

void Keyboard::draw(ImGuiRenderer* renderer)
{
    // Custom keyboard is rendered by Android (CustomKeyboard.java).
    // Keep native widget non-drawing to avoid double UI.
    Widget::draw(renderer);
}

void Keyboard::setActiveLayout(KeyboardLayout::Type type)
{
    m_activeLayout->setVisible(false);

    switch (type)
    {
        case KeyboardLayout::Type::ENG_LOWER:
            m_layoutLowerENG->setVisible(true);
            m_activeLayout = m_layoutLowerENG;
            break;

        case KeyboardLayout::Type::ENG_UPPER:
            m_layoutUpperENG->setVisible(true);
            m_activeLayout = m_layoutUpperENG;
            break;

        case KeyboardLayout::Type::RU_LOWER:
            m_layoutLowerRU->setVisible(true);
            m_activeLayout = m_layoutLowerRU;
            break;

        case KeyboardLayout::Type::RU_UPPER:
            m_layoutUpperRU->setVisible(true);
            m_activeLayout = m_layoutUpperRU;
            break;

        case KeyboardLayout::Type::NUM:
            m_layoutNUM->setVisible(true);
            m_activeLayout = m_layoutNUM;
            break;
    }

    m_activeLayoutType = type;
}

void Keyboard::changeCase(KeyboardLayout::KeyCase key_case)
{
    switch (key_case)
    {
        case KeyboardLayout::KeyCase::LOWER:
            if (m_activeLayoutType == KeyboardLayout::Type::ENG_UPPER) setActiveLayout(KeyboardLayout::Type::ENG_LOWER);

            if (m_activeLayoutType == KeyboardLayout::Type::RU_UPPER) setActiveLayout(KeyboardLayout::Type::RU_LOWER);

            break;

        case KeyboardLayout::KeyCase::UPPER:
            if (m_activeLayoutType == KeyboardLayout::Type::ENG_LOWER) setActiveLayout(KeyboardLayout::Type::ENG_UPPER);

            if (m_activeLayoutType == KeyboardLayout::Type::RU_LOWER) setActiveLayout(KeyboardLayout::Type::RU_UPPER);

            break;
    }


}

void Keyboard::show(Widget* caller)
{
    if(pJavaWrapper != NULL) {
        pJavaWrapper->HideSpeed();
        pJavaWrapper->HideHudLogo();
    }

    // Always use Android CustomKeyboard (Java) instead of native drawn keyboard.
    // Native widget stays hidden.
    m_history->reset();
    m_input->clear();
    this->setVisible(false);
    pGame->EnableGameInput(false);

    if (pJavaWrapper != NULL) {
        // NOTE: CJavaWrapper::ShowKeyboard must show CustomKeyboard overlay (not system IME).
        pJavaWrapper->ShowKeyboard();
    }

    m_caller = caller;
}


void Keyboard::hide()
{
    // Hide Android CustomKeyboard (Java) and restore game input.
    if (pJavaWrapper != NULL) {
        pJavaWrapper->HideKeyboard();
    }

    this->setVisible(false);
    pGame->EnableGameInput(true);

    if(pJavaWrapper != NULL) {
        pJavaWrapper->ShowHudLogo();
    }

    m_caller = nullptr;
}


void Keyboard::send()
{
    //if (m_caller) m_caller->keyboardEvent(this->input()->inputString());
    const std::string input = this->input()->inputString();

    m_history->add(input);
    if (m_caller) m_caller->keyboardEvent(input);
    this->hide();
}

void Keyboard::sendForGB(JNIEnv *pEnv, jobject /*thiz*/, jbyteArray utf8Bytes)
{
    if (!pEnv || !utf8Bytes) return;

    const jsize len = pEnv->GetArrayLength(utf8Bytes);
    if (len <= 0) {
        if (m_caller) m_caller->keyboardEvent(std::string());
        hide();
        return;
    }

    jbyte* elements = pEnv->GetByteArrayElements(utf8Bytes, nullptr);
    if (!elements) return;

    std::string utf8((const char*)elements, (size_t)len);
    pEnv->ReleaseByteArrayElements(utf8Bytes, elements, JNI_ABORT);
// Source comment
// Source comment
    std::string input = Utf8ToCp1251(utf8);

    if (m_caller) m_caller->keyboardEvent(input);
    hide();
}

void Keyboard::activateEvent(bool active)
{
    if (active == false) this->hide();
}

/* KeyboardInput */
KeyboardInput::KeyboardInput()
{
    m_buttonTub = new Button("/", UISettings::fontSize());
    this->addChild(m_buttonTub);
    m_buttonPrev = new Button("<<", UISettings::fontSize());
    this->addChild(m_buttonPrev);
    m_buttonNext = new Button(">>", UISettings::fontSize());
    this->addChild(m_buttonNext);

    m_buttonPrev->setCallback([]()
                              {
                                  std::string text = pUI->keyboard()->history()->prev();
                                  pUI->keyboard()->input()->setInputString(text);
                              }
    );

    m_buttonNext->setCallback([]()
                              {
                                  std::string text = pUI->keyboard()->history()->next();
                                  pUI->keyboard()->input()->setInputString(text);
                              }
    );

    m_buttonTub->setCallback([]()
                             {
                                 //std::string text = pUI->keyboard()->history()->prev();
                                 pUI->keyboard()->input()->setInputString("/");
                             }
    );

    m_buttonPrev->setVisible(true);
    m_buttonNext->setVisible(true);
    m_buttonTub->setVisible(true);
}

void KeyboardInput::performLayout()
{
    Widget::performLayout();

    m_buttonTub->setPosition(
            ImVec2(width() - (m_buttonTub->width() + UISettings::padding() + m_buttonPrev->width()*2.3 + UISettings::padding()),
                   (height() - m_buttonTub->height()) / 2));
    m_buttonPrev->setPosition(
            ImVec2(width() - (m_buttonPrev->width() + UISettings::padding() + m_buttonNext->width() + UISettings::padding()),
                   (height() - m_buttonPrev->height()) / 2));
    m_buttonNext->setPosition(
            ImVec2(width() - (m_buttonNext->width() + UISettings::padding()),
                   (height() - m_buttonNext->height()) / 2));
}

void KeyboardInput::addCharToInput(char value)
{
    m_input += value;
    m_caption = Encoding::cp2utf(m_input);
}

void KeyboardInput::popCharFromInput()
{
    if (m_input.empty()) return;

    m_input.pop_back();
    m_caption = Encoding::cp2utf(m_input);
}

void KeyboardInput::draw(ImGuiRenderer* renderer)
{
    float divLinePosY = (absolutePosition().y + size().y) - UISettings::outlineSize();
    float font_sz = UISettings::fontSize();

    renderer->drawText(absolutePosition() + ImVec2(UISettings::padding(), (height() - font_sz) / 2),
                       ImColor(1.0f, 1.0f, 1.0f), m_caption, false, font_sz);

    renderer->drawLine(
            ImVec2(absolutePosition().x, divLinePosY),
            ImVec2(absolutePosition().x + size().x, divLinePosY),
            ImColor(0xF5, 0x91, 0x32), UISettings::outlineSize()
    );

    Widget::draw(renderer);
}

/* KeyboardLayout */

KeyboardLayout::KeyboardLayout()
        : Layout(Orientation::VERTICAL)
{
    for (int i = 0; i < 5; i++)
    {
        m_rows[i] = new Row();
        this->addChild(m_rows[i]);
    }
}

void KeyboardLayout::performLayout()
{
    Layout::performLayout();
}

/* KeyboardLayout::Row */

KeyboardLayout::Row::Row()
        : Layout(Orientation::HORIZONTAL)
{

}

KeyboardLayout::Row::Key* KeyboardLayout::Row::addKey(const std::string&  caption, char value)
{
    Key* key = new Key(caption, value);
    this->addChild(key);
    return key;
}

KeyboardLayout::Row::Key* KeyboardLayout::Row::addKey(ExtendedKey extended_key)
{
    Key* key = new Key(extended_key);
    this->addChild(key);
    return key;
}

/* KeyboardLayout::Row::Key */

KeyboardLayout::Row::Key::Key(const std::string& caption, char value)
        : Button(caption)
{
    m_extendedKey = ExtendedKey::NONE;
    m_value = value;
}

KeyboardLayout::Row::Key::Key(ExtendedKey extended_key)
        : Button("")
{
    switch (extended_key)
    {
        case ExtendedKey::NUM:
            this->setCaption(std::string("123"));
            break;
        case ExtendedKey::LANG_ENG:
            this->setCaption(std::string("ENG"));
            break;

        case ExtendedKey::LANG_RU:
            this->setCaption(std::string("RUS"));
    }

    m_extendedKey = extended_key;
}

void KeyboardLayout::Row::Key::draw(ImGuiRenderer* renderer)
{
    if (focused()) renderer->drawRect(absolutePosition(), absolutePosition() + size(), ImColor(0xF5, 0x91, 0x32), true);

    switch (m_extendedKey)
    {
        case ExtendedKey::SHIFT_ON:
            renderer->drawTriangle(
                    ImVec2(absolutePosition().x + width() * 0.37f, absolutePosition().y + height() * 0.50f),
                    ImVec2(absolutePosition().x + width() * 0.50f, absolutePosition().y + height() * 0.25f),
                    ImVec2(absolutePosition().x + width() * 0.63f, absolutePosition().y + height() * 0.50f),
                    ImColor(1.0f, 1.0f, 1.0f), true
            );
            renderer->drawRect(
                    ImVec2(absolutePosition().x + width() * 0.44f, absolutePosition().y + height() * 0.50f - 1),
                    ImVec2(absolutePosition().x + width() * 0.56f, absolutePosition().y + height() * 0.68f),
                    ImColor(1.0f, 1.0f, 1.0f), true
            );
            break;

        case ExtendedKey::SHIFT_OFF:
            renderer->drawTriangle(
                    ImVec2(absolutePosition().x + width() * 0.37f, absolutePosition().y + height() * 0.50f),
                    ImVec2(absolutePosition().x + width() * 0.50f, absolutePosition().y + height() * 0.25f),
                    ImVec2(absolutePosition().x + width() * 0.63f, absolutePosition().y + height() * 0.50f),
                    ImColor(0xF5, 0x91, 0x32), true
            );
            renderer->drawRect(
                    ImVec2(absolutePosition().x + width() * 0.44f, absolutePosition().y + height() * 0.50f - 1),
                    ImVec2(absolutePosition().x + width() * 0.56f, absolutePosition().y + height() * 0.68f),
                    ImColor(0xF5, 0x91, 0x32), true
            );
            break;

        case ExtendedKey::BACKSPACE:
            static ImVec2 points[5];
            points[0] = ImVec2(absolutePosition().x + width() * 0.35f, absolutePosition().y + height() * 0.50f);
            points[1] = ImVec2(absolutePosition().x + width() * 0.45f, absolutePosition().y + height() * 0.25f);
            points[2] = ImVec2(absolutePosition().x + width() * 0.65f, absolutePosition().y + height() * 0.25f);
            points[3] = ImVec2(absolutePosition().x + width() * 0.65f, absolutePosition().y + height() * 0.65f);
            points[4] = ImVec2(absolutePosition().x + width() * 0.45f, absolutePosition().y + height() * 0.65f);
            renderer->drawConvexPolyFilled(points, 5, ImColor(1.0f, 1.0f, 1.0f));
            break;

        case ExtendedKey::SPACE:
            renderer->drawRect(
                    ImVec2(absolutePosition().x + width() * 0.07f, absolutePosition().y + height() * 0.35f),
                    ImVec2(absolutePosition().x + width() * 0.93f, absolutePosition().y + height() * 0.65f),
                    ImColor(1.0f, 1.0f, 1.0f), true
            );
            break;

        case ExtendedKey::SEND:
            renderer->drawTriangle(
                    ImVec2(absolutePosition().x + width() * 0.3f, absolutePosition().y + height() * 0.25f),
                    ImVec2(absolutePosition().x + width() * 0.3f, absolutePosition().y + height() * 0.75f),
                    ImVec2(absolutePosition().x + width() * 0.7f, absolutePosition().y + height() * 0.50f),
                    ImColor(1.0f, 1.0f, 1.0f), true
            );
            break;
    }

    Widget::draw(renderer);
}

void KeyboardLayout::Row::Key::touchPopEvent()
{
    Keyboard* keyboard = dynamic_cast<Keyboard*>(this->parent()->parent()->parent());

    switch (m_extendedKey)
    {
        case ExtendedKey::BACKSPACE:
            keyboard->input()->popCharFromInput();
            break;

        case ExtendedKey::SPACE:
            keyboard->input()->addCharToInput(' ');
            break;

        case ExtendedKey::SEND:
            keyboard->send();
            break;

        case ExtendedKey::SHIFT_ON:
            keyboard->changeCase(KeyCase::UPPER);
            break;

        case ExtendedKey::SHIFT_OFF:
            keyboard->changeCase(KeyCase::LOWER);
            break;

        case ExtendedKey::LANG_RU:
            keyboard->setActiveLayout(KeyboardLayout::Type::RU_LOWER);
            break;

        case ExtendedKey::LANG_ENG:
            keyboard->setActiveLayout(KeyboardLayout::Type::ENG_LOWER);
            break;

        case ExtendedKey::NUM:
            keyboard->setActiveLayout(KeyboardLayout::Type::NUM);
            break;

        case ExtendedKey::NONE:
            keyboard->input()->addCharToInput(m_value);
            break;
    }
}

/* KeyboardLayoutLowerENG */

KeyboardLayoutLowerENG::KeyboardLayoutLowerENG()
        : KeyboardLayout()
{

}

void KeyboardLayoutLowerENG::performLayout()
{
    m_rows[0]->setPadding(0.0f);
    m_rows[0]->setSpacing(0.0f);
    m_rows[0]->addKey(std::string ("q"), 'q');
    m_rows[0]->addKey(std::string ("w"), 'w');
    m_rows[0]->addKey(std::string ("e"), 'e');
    m_rows[0]->addKey(std::string ("r"), 'r');
    m_rows[0]->addKey(std::string ("t"), 't');
    m_rows[0]->addKey(std::string ("y"), 'y');
    m_rows[0]->addKey(std::string ("u"), 'u');
    m_rows[0]->addKey(std::string ("i"), 'i');
    m_rows[0]->addKey(std::string ("o"), 'o');
    m_rows[0]->addKey(std::string ("p"), 'p');

    ImVec2 keySize = ImVec2(width() / 10, UISettings::keyboardRowHeight());
    float padding = keySize.x / 2;
    m_rows[1]->setPadding(0.0f);
    m_rows[1]->setSpacing(0.0f);
    m_rows[1]->setPaddingLeft(padding);
    m_rows[1]->setPaddingRight(padding);
    m_rows[1]->addKey(std::string ("a"), 'a');
    m_rows[1]->addKey(std::string ("s"), 's');
    m_rows[1]->addKey(std::string ("d"), 'd');
    m_rows[1]->addKey(std::string ("f"), 'f');
    m_rows[1]->addKey(std::string ("g"), 'g');
    m_rows[1]->addKey(std::string ("h"), 'h');
    m_rows[1]->addKey(std::string ("j"), 'j');
    m_rows[1]->addKey(std::string ("k"), 'k');
    m_rows[1]->addKey(std::string ("l"), 'l');

    m_rows[2]->setPadding(0.0f);
    m_rows[2]->setSpacing(0.0f);
    m_rows[2]->addKey(ExtendedKey::SHIFT_ON)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));
    m_rows[2]->addKey(std::string ("z"), 'z');
    m_rows[2]->addKey(std::string ("x"), 'x');
    m_rows[2]->addKey(std::string ("c"), 'c');
    m_rows[2]->addKey(std::string ("v"), 'v');
    m_rows[2]->addKey(std::string ("b"), 'b');
    m_rows[2]->addKey(std::string ("n"), 'n');
    m_rows[2]->addKey(std::string ("m"), 'm');
    m_rows[2]->addKey(ExtendedKey::BACKSPACE)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    m_rows[3]->setPadding(0.0f);
    m_rows[3]->setSpacing(0.0f);
    /*m_rows[4]->addKey(std::string ("/", '/')->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));
    m_rows[4]->addKey(ExtendedKey::NUM);
    m_rows[4]->addKey(ExtendedKey::LANG_RU);*/
    m_rows[3]->addKey(ExtendedKey::NUM);
    m_rows[3]->addKey(ExtendedKey::LANG_ENG);
    m_rows[3]->addKey(ExtendedKey::LANG_RU);
    m_rows[3]->addKey(ExtendedKey::SPACE)->setFixedSize(ImVec2(keySize.x * 3, 0.0f));
    m_rows[3]->addKey(std::string ("/"), '/');
    m_rows[3]->addKey(std::string ("?"), '?');
    m_rows[3]->addKey(std::string ("."), '.');
    m_rows[3]->addKey(ExtendedKey::SEND)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    KeyboardLayout::performLayout();
}

/* KeyboardLayoutUpperENG */

KeyboardLayoutUpperENG::KeyboardLayoutUpperENG()
        : KeyboardLayout()
{

}

void KeyboardLayoutUpperENG::performLayout()
{
    m_rows[0]->setPadding(0.0f);
    m_rows[0]->setSpacing(0.0f);
    m_rows[0]->addKey(std::string ("Q"), 'Q');
    m_rows[0]->addKey(std::string ("W"), 'W');
    m_rows[0]->addKey(std::string ("E"), 'E');
    m_rows[0]->addKey(std::string ("R"), 'R');
    m_rows[0]->addKey(std::string ("T"), 'T');
    m_rows[0]->addKey(std::string ("Y"), 'Y');
    m_rows[0]->addKey(std::string ("U"), 'U');
    m_rows[0]->addKey(std::string ("I"), 'I');
    m_rows[0]->addKey(std::string ("O"), 'O');
    m_rows[0]->addKey(std::string ("P"), 'P');

    ImVec2 keySize = ImVec2(width() / 10, UISettings::keyboardRowHeight());
    float padding = keySize.x / 2;
    m_rows[1]->setPadding(0.0f);
    m_rows[1]->setSpacing(0.0f);
    m_rows[1]->setPaddingLeft(padding);
    m_rows[1]->setPaddingRight(padding);
    m_rows[1]->addKey(std::string ("A"), 'A');
    m_rows[1]->addKey(std::string ("S"), 'S');
    m_rows[1]->addKey(std::string ("D"), 'D');
    m_rows[1]->addKey(std::string ("F"), 'F');
    m_rows[1]->addKey(std::string ("G"), 'G');
    m_rows[1]->addKey(std::string ("H"), 'H');
    m_rows[1]->addKey(std::string ("J"), 'J');
    m_rows[1]->addKey(std::string ("K"), 'K');
    m_rows[1]->addKey(std::string ("L"), 'L');

    m_rows[2]->setPadding(0.0f);
    m_rows[2]->setSpacing(0.0f);
    m_rows[2]->addKey(ExtendedKey::SHIFT_OFF)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));
    m_rows[2]->addKey(std::string ("Z"), 'Z');
    m_rows[2]->addKey(std::string ("X"), 'X');
    m_rows[2]->addKey(std::string ("C"), 'C');
    m_rows[2]->addKey(std::string ("V"), 'V');
    m_rows[2]->addKey(std::string ("B"), 'B');
    m_rows[2]->addKey(std::string ("N"), 'N');
    m_rows[2]->addKey(std::string ("M"), 'M');
    m_rows[2]->addKey(ExtendedKey::BACKSPACE)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    m_rows[3]->setPadding(0.0f);
    m_rows[3]->setSpacing(0.0f);
    m_rows[3]->addKey(ExtendedKey::NUM);//m_rows[4]->addKey(std::string ("/", '/')->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));
    m_rows[3]->addKey(ExtendedKey::LANG_ENG);
    m_rows[3]->addKey(ExtendedKey::LANG_RU);
    m_rows[3]->addKey(ExtendedKey::SPACE)->setFixedSize(ImVec2(keySize.x * 3, 0.0f));
    m_rows[3]->addKey(std::string ("/"), '/');//m_rows[4]->addKey(std::string (",", ',');
    m_rows[3]->addKey(std::string ("?"), '?');
    m_rows[3]->addKey(std::string ("."), '.');
    m_rows[3]->addKey(ExtendedKey::SEND)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    KeyboardLayout::performLayout();
}

/* KeyboardLayoutLowerRU */

KeyboardLayoutLowerRU::KeyboardLayoutLowerRU()
        : KeyboardLayout()
{

}

void KeyboardLayoutLowerRU::performLayout()
{
// Source comment
    m_rows[0]->setPadding(0.0f);
    m_rows[0]->setSpacing(0.0f);
    m_rows[0]->addKey(Encoding::cp2utf("\xE9"), '\xE9'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xF6"), '\xF6'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xF3"), '\xF3'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xEA"), '\xEA'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xE5"), '\xE5'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xED"), '\xED'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xE3"), '\xE3'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xF8"), '\xF8'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xF9"), '\xF9'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xE7"), '\xE7'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xF5"), '\xF5'); // Text
    m_rows[0]->addKey(Encoding::cp2utf("\xFA"), '\xFA'); // Text
// Source comment
    m_rows[1]->setPadding(0.0f);
    m_rows[1]->setSpacing(0.0f);
    m_rows[1]->addKey(Encoding::cp2utf("\xF4"), '\xF4'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xFB"), '\xFB'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xE2"), '\xE2'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xE0"), '\xE0'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xEF"), '\xEF'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xF0"), '\xF0'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xEE"), '\xEE'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xEB"), '\xEB'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xE4"), '\xE4'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xE6"), '\xE6'); // Text
    m_rows[1]->addKey(Encoding::cp2utf("\xFD"), '\xFD'); // Text
// Source comment
    ImVec2 keySize = ImVec2(width() / 11, UISettings::keyboardRowHeight());
    m_rows[2]->setPadding(0.0f);
    m_rows[2]->setSpacing(0.0f);

    m_rows[2]->addKey(ExtendedKey::SHIFT_ON)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    m_rows[2]->addKey(Encoding::cp2utf("\xFF"), '\xFF'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xF7"), '\xF7'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xF1"), '\xF1'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xEC"), '\xEC'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xE8"), '\xE8'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xF2"), '\xF2'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xFC"), '\xFC'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xE1"), '\xE1'); // Text
    m_rows[2]->addKey(Encoding::cp2utf("\xFE"), '\xFE'); // Text

    m_rows[2]->addKey(ExtendedKey::BACKSPACE)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    // Row 3
    m_rows[3]->setPadding(0.0f);
    m_rows[3]->setSpacing(0.0f);

    m_rows[3]->addKey(ExtendedKey::NUM);
    m_rows[3]->addKey(ExtendedKey::LANG_ENG);
    m_rows[3]->addKey(ExtendedKey::LANG_RU);
    m_rows[3]->addKey(ExtendedKey::SPACE)->setFixedSize(ImVec2(keySize.x * 3.0f, 0.0f));
    m_rows[3]->addKey(std::string("/"), '/');
    m_rows[3]->addKey(std::string("?"), '?');
    m_rows[3]->addKey(std::string("."), '.');
    m_rows[3]->addKey(ExtendedKey::SEND)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    KeyboardLayout::performLayout();
}

/* KeyboardLayoutUpperRU */

KeyboardLayoutUpperRU::KeyboardLayoutUpperRU()
        : KeyboardLayout()
{
}

void KeyboardLayoutUpperRU::performLayout()
{
// Source comment
    m_rows[0]->setPadding(0.0f);
    m_rows[0]->setSpacing(0.0f);
    m_rows[0]->addKey(Encoding::cp2utf("\xC9"), '\xC9'); // Y
    m_rows[0]->addKey(Encoding::cp2utf("\xD6"), '\xD6'); // Ts
    m_rows[0]->addKey(Encoding::cp2utf("\xD3"), '\xD3'); // U
    m_rows[0]->addKey(Encoding::cp2utf("\xCA"), '\xCA'); // K
    m_rows[0]->addKey(Encoding::cp2utf("\xC5"), '\xC5'); // E
    m_rows[0]->addKey(Encoding::cp2utf("\xCD"), '\xCD'); // N
    m_rows[0]->addKey(Encoding::cp2utf("\xC3"), '\xC3'); // G
    m_rows[0]->addKey(Encoding::cp2utf("\xD8"), '\xD8'); // Sh
    m_rows[0]->addKey(Encoding::cp2utf("\xD9"), '\xD9'); // Shch
    m_rows[0]->addKey(Encoding::cp2utf("\xC7"), '\xC7'); // Z
    m_rows[0]->addKey(Encoding::cp2utf("\xD5"), '\xD5'); // Kh
    m_rows[0]->addKey(Encoding::cp2utf("\xDA"), '\xDA'); // Text

    // Row 1: F Y V A P R O L D Zh E
    m_rows[1]->setPadding(0.0f);
    m_rows[1]->setSpacing(0.0f);
    m_rows[1]->addKey(Encoding::cp2utf("\xD4"), '\xD4'); // F
    m_rows[1]->addKey(Encoding::cp2utf("\xDB"), '\xDB'); // Y
    m_rows[1]->addKey(Encoding::cp2utf("\xC2"), '\xC2'); // V
    m_rows[1]->addKey(Encoding::cp2utf("\xC0"), '\xC0'); // A
    m_rows[1]->addKey(Encoding::cp2utf("\xCF"), '\xCF'); // P
    m_rows[1]->addKey(Encoding::cp2utf("\xD0"), '\xD0'); // R
    m_rows[1]->addKey(Encoding::cp2utf("\xCE"), '\xCE'); // O
    m_rows[1]->addKey(Encoding::cp2utf("\xCB"), '\xCB'); // L
    m_rows[1]->addKey(Encoding::cp2utf("\xC4"), '\xC4'); // D
    m_rows[1]->addKey(Encoding::cp2utf("\xC6"), '\xC6'); // Zh
    m_rows[1]->addKey(Encoding::cp2utf("\xDD"), '\xDD'); // E

    // Row 2: SHIFT_OFF + Ya Ch S M I T  B Yu + BACKSPACE
    ImVec2 keySize = ImVec2(width() / 11, UISettings::keyboardRowHeight());
    m_rows[2]->setPadding(0.0f);
    m_rows[2]->setSpacing(0.0f);

    m_rows[2]->addKey(ExtendedKey::SHIFT_OFF)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    m_rows[2]->addKey(Encoding::cp2utf("\xDF"), '\xDF'); // Ya
    m_rows[2]->addKey(Encoding::cp2utf("\xD7"), '\xD7'); // Ch
    m_rows[2]->addKey(Encoding::cp2utf("\xD1"), '\xD1'); // S
    m_rows[2]->addKey(Encoding::cp2utf("\xCC"), '\xCC'); // M
    m_rows[2]->addKey(Encoding::cp2utf("\xC8"), '\xC8'); // I
    m_rows[2]->addKey(Encoding::cp2utf("\xD2"), '\xD2'); // T
    m_rows[2]->addKey(Encoding::cp2utf("\xDC"), '\xDC'); // 
    m_rows[2]->addKey(Encoding::cp2utf("\xC1"), '\xC1'); // B
    m_rows[2]->addKey(Encoding::cp2utf("\xDE"), '\xDE'); // Yu

    m_rows[2]->addKey(ExtendedKey::BACKSPACE)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    // Row 3
    m_rows[3]->setPadding(0.0f);
    m_rows[3]->setSpacing(0.0f);

    m_rows[3]->addKey(ExtendedKey::NUM);
    m_rows[3]->addKey(ExtendedKey::LANG_ENG);
    m_rows[3]->addKey(ExtendedKey::LANG_RU);
    m_rows[3]->addKey(ExtendedKey::SPACE)->setFixedSize(ImVec2(keySize.x * 3.0f, 0.0f));
    m_rows[3]->addKey(std::string("/"), '/');
    m_rows[3]->addKey(std::string("?"), '?');
    m_rows[3]->addKey(std::string("."), '.');
    m_rows[3]->addKey(ExtendedKey::SEND)->setFixedSize(ImVec2(keySize.x * 1.5f, 0.0f));

    KeyboardLayout::performLayout();
}

/* KeyboardLayoutNUM */

KeyboardLayoutNUM::KeyboardLayoutNUM()
        : KeyboardLayout()
{

}

void KeyboardLayoutNUM::performLayout()
{
    m_rows[0]->setPadding(0.0f);
    m_rows[0]->setSpacing(0.0f);
    m_rows[0]->addKey(std::string ("1"), '1');
    m_rows[0]->addKey(std::string ("2"), '2');
    m_rows[0]->addKey(std::string ("3"), '3');
    m_rows[0]->addKey(std::string ("4"), '4');
    m_rows[0]->addKey(std::string ("5"), '5');
    m_rows[0]->addKey(std::string ("6"), '6');
    m_rows[0]->addKey(std::string ("7"), '7');
    m_rows[0]->addKey(std::string ("8"), '8');
    m_rows[0]->addKey(std::string ("9"), '9');
    m_rows[0]->addKey(std::string ("0"), '0');

    m_rows[1]->setPadding(0.0f);
    m_rows[1]->setSpacing(0.0f);
    m_rows[1]->addKey(std::string ("@"), '@');
    m_rows[1]->addKey(std::string ("#"), '#');
    m_rows[1]->addKey(std::string ("$"), '$');
    m_rows[1]->addKey(std::string ("%"), '%');
    m_rows[1]->addKey(std::string ("\""), '\"');
    m_rows[1]->addKey(std::string ("*"), '*');
    m_rows[1]->addKey(std::string ("("), '(');
    m_rows[1]->addKey(std::string (")"), ')');
    m_rows[1]->addKey(std::string ("-"), '-');
    m_rows[1]->addKey(std::string ("_"), '_');

    m_rows[2]->setPadding(0.0f);
    m_rows[2]->setSpacing(0.0f);
    m_rows[2]->addKey(std::string ("."), '.');
    m_rows[2]->addKey(std::string (":"), ':');
    m_rows[2]->addKey(std::string (";"), ';');
    m_rows[2]->addKey(std::string ("+"), '+');
    m_rows[2]->addKey(std::string ("="), '=');
    m_rows[2]->addKey(std::string ("<"), '<');
    m_rows[2]->addKey(std::string (">"), '>');
    m_rows[2]->addKey(std::string ("["), '[');
    m_rows[2]->addKey(std::string ("]"), ']');
    m_rows[2]->addKey(ExtendedKey::BACKSPACE);

    ImVec2 keySize = ImVec2(width() / 10, UISettings::keyboardRowHeight());

    m_rows[3]->setPadding(0.0f);
    m_rows[3]->setSpacing(0.0f);
    //m_rows[4]->addKey(std::string ("/", '/');
    //m_rows[4]->addKey(ExtendedKey::LANG_ENG);
    //m_rows[4]->addKey(std::string (",", ',');
    m_rows[3]->addKey(ExtendedKey::NUM);
    m_rows[3]->addKey(ExtendedKey::LANG_ENG);
    m_rows[3]->addKey(ExtendedKey::LANG_RU);
    m_rows[3]->addKey(ExtendedKey::SPACE)->setFixedSize(ImVec2(keySize.x * 4, 0.0f));
    m_rows[3]->addKey(std::string ("/"), '/');//m_rows[4]->addKey(std::string ("?", '?');
    m_rows[3]->addKey(std::string ("?"), '?');
    m_rows[3]->addKey(std::string ("!"), '!');
    m_rows[3]->addKey(ExtendedKey::SEND);

    KeyboardLayout::performLayout();
}

KeyboardHistory::KeyboardHistory()
{
    m_index = 0;
    m_count = 0;
    m_vMessages.resize(KEYBOARD_MAX_HISTORY_MESSAGES);
}

void KeyboardHistory::add(const std::string& input)
{
    for (int i = KEYBOARD_MAX_HISTORY_MESSAGES - 2; i > 0; i--)
    {
        std::string str = m_vMessages[i];
        m_vMessages[i] = m_vMessages[i - 1];
        m_vMessages[i - 1] = str;
    }

    m_vMessages[0] = input;
    if (m_count < KEYBOARD_MAX_HISTORY_MESSAGES) m_count++;
}

void KeyboardHistory::reset()
{
    m_index = 0;
}

const std::string KeyboardHistory::next()
{
    if (m_count == 0) return "";

    std::string str = m_vMessages[m_index];

    if (m_index < m_count - 1) m_index++;
    return str;
}

const std::string KeyboardHistory::prev()
{
    if (m_count == 0) return "";

    std::string str = m_vMessages[m_index];
    if (m_index > 0) m_index--;
    return str;
}

// ============================================================
// JNI bridge from Java CustomKeyboard -> native UI Keyboard
// ============================================================
extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_CustomKeyboard_nativeOnInputEnd(JNIEnv* env, jclass /*clazz*/, jbyteArray utf8)
{
    if(pUI && pUI->keyboard())
    {
        pUI->keyboard()->sendForGB(env, nullptr, utf8);
    }


}
// ============================================================
extern "C"
JNIEXPORT void JNICALL
Java_com_brevo_mobile_game_ui_CustomKeyboard_nativeOnKeyboardClose(JNIEnv* /*env*/, jclass /*clazz*/)
{
    if (pUI && pUI->keyboard())
    {
        pUI->keyboard()->hide(); // Text game input, Text Text Text pJavaWrapper->HideKeyboard()
    }
    else
    {
// Source comment
        if (pGame) pGame->EnableGameInput(true);
        if (pJavaWrapper) pJavaWrapper->HideKeyboard();
    }
}