package org.openit5.weather;

/**
 * WMO weather code mappings to localized ES/EN labels and vector icon categories.
 */
public final class WeatherCodes {

    public enum Category {
        CLEAR,
        PARTLY,
        CLOUDY,
        FOG,
        DRIZZLE,
        RAIN,
        SNOW,
        STORM
    }

    private WeatherCodes() {}

    public static Category category(int code) {
        if (code == 0 || code == 1) return Category.CLEAR;
        if (code == 2) return Category.PARTLY;
        if (code == 3) return Category.CLOUDY;
        if (code == 45 || code == 48) return Category.FOG;
        if (code >= 51 && code <= 57) return Category.DRIZZLE;
        if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return Category.RAIN;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return Category.SNOW;
        if (code >= 95 && code <= 99) return Category.STORM;
        return Category.CLOUDY;
    }

    public static String label(int code) {
        switch (code) {
            case 0: return I18n.t("Despejado", "Clear");
            case 1: return I18n.t("Mayormente despejado", "Mainly clear");
            case 2: return I18n.t("Parcialmente nublado", "Partly cloudy");
            case 3: return I18n.t("Nublado", "Overcast");
            case 45: return I18n.t("Niebla", "Fog");
            case 48: return I18n.t("Niebla helada", "Rime fog");
            case 51: return I18n.t("Llovizna ligera", "Light drizzle");
            case 53: return I18n.t("Llovizna", "Drizzle");
            case 55: return I18n.t("Llovizna densa", "Dense drizzle");
            case 56:
            case 57: return I18n.t("Llovizna helada", "Freezing drizzle");
            case 61: return I18n.t("Lluvia ligera", "Light rain");
            case 63: return I18n.t("Lluvia moderada", "Moderate rain");
            case 65: return I18n.t("Lluvia fuerte", "Heavy rain");
            case 66:
            case 67: return I18n.t("Lluvia helada", "Freezing rain");
            case 71: return I18n.t("Nieve ligera", "Light snow");
            case 73: return I18n.t("Nieve moderada", "Moderate snow");
            case 75: return I18n.t("Nieve fuerte", "Heavy snow");
            case 77: return I18n.t("Granizo fino", "Snow grains");
            case 80: return I18n.t("Chubascos ligeros", "Light showers");
            case 81: return I18n.t("Chubascos", "Showers");
            case 82: return I18n.t("Chubascos fuertes", "Heavy showers");
            case 85:
            case 86: return I18n.t("Nevadas intermitentes", "Snow showers");
            case 95: return I18n.t("Tormenta eléctrica", "Thunderstorm");
            case 96:
            case 99: return I18n.t("Tormenta con granizo", "Thunderstorm & hail");
            default: return I18n.t("Condición variable", "Variable");
        }
    }

    public static String shortLabel(int code) {
        switch (category(code)) {
            case CLEAR: return I18n.t("Despejado", "Clear");
            case PARTLY: return I18n.t("Parc. nub.", "Partly cl.");
            case CLOUDY: return I18n.t("Nublado", "Cloudy");
            case FOG: return I18n.t("Niebla", "Fog");
            case DRIZZLE: return I18n.t("Llovizna", "Drizzle");
            case RAIN: return I18n.t("Lluvia", "Rain");
            case SNOW: return I18n.t("Nieve", "Snow");
            case STORM: return I18n.t("Tormenta", "Storm");
            default: return I18n.t("Variable", "Variable");
        }
    }
}
