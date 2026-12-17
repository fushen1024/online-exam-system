package com.exam.util;

import com.exam.common.Constants;

/**
 * 地理距离计算（Haversine 公式）。
 * <p>
 * R = 6371000 米；distance = R · 2 · atan2(√a, √(1-a))
 */
public final class GeoUtil {

    private GeoUtil() {
    }

    /**
     * 计算两点间球面距离（米）。
     *
     * @param lat1 纬度 1（度）
     * @param lng1 经度 1（度）
     * @param lat2 纬度 2（度）
     * @param lng2 经度 2（度）
     * @return 距离（米）
     */
    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double deltaPhi = Math.toRadians(lat2 - lat1);
        double deltaLambda = Math.toRadians(lng2 - lng1);

        double a = Math.sin(deltaPhi / 2) * Math.sin(deltaPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2)
                * Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Constants.EARTH_RADIUS_M * c;
    }

    /** 保留两位小数 */
    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
