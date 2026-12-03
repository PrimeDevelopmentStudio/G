//
// Created by Brevo on 20.10.2025.
//
#pragma once

#include <string>
// )
struct Brevo
{
    std::string szHost = "141.95.234.17";
    int iPort = 2045;
};

inline Brevo GetBrevo()
{
    Brevo config;
    return config;
}

