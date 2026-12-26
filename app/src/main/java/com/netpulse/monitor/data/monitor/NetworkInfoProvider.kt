package com.netpulse.monitor.data.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import com.netpulse.monitor.domain.model.ConnectionType
import com.netpulse.monitor.domain.model.NetworkDetails
import java.net.Inet4Address
import java.net.NetworkInterface

class NetworkInfoProvider(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    fun getCurrentNetworkDetails(): NetworkDetails {
        val activeNetwork = connectivityManager.activeNetwork
            ?: return NetworkDetails(isConnected = false, connectionType = ConnectionType.NONE)
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork)
            ?: return NetworkDetails(isConnected = false, connectionType = ConnectionType.NONE)

        val isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val isMetered = connectivityManager.isActiveNetworkMetered

        val connectionType = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> resolveCellularGeneration()
            else -> ConnectionType.OTHER
        }

        var label = when (connectionType) {
            ConnectionType.WIFI -> "Wi-Fi"
            ConnectionType.MOBILE_5G -> "5G"
            ConnectionType.MOBILE_4G -> "4G LTE"
            ConnectionType.MOBILE_3G -> "3G"
            ConnectionType.MOBILE_2G -> "2G"
            ConnectionType.ETHERNET -> "Ethernet"
            ConnectionType.OTHER -> "Connected"
            ConnectionType.NONE -> "Offline"
        }

        var rssi: Int? = null
        var signalLevel = if (isConnected) 3 else 0
        var linkSpeed: Int? = null
        var freqMhz: Int? = null

        if (connectionType == ConnectionType.WIFI) {
            val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                caps.transportInfo is WifiInfo
            ) {
                caps.transportInfo as WifiInfo
            } else {
                @Suppress("DEPRECATION")
                runCatching { wifiManager.connectionInfo }.getOrNull()
            }

            if (wifiInfo != null) {
                rssi = wifiInfo.rssi.takeIf { it in -120..-1 }
                linkSpeed = wifiInfo.linkSpeed.takeIf { it > 0 }
                freqMhz = wifiInfo.frequency.takeIf { it > 0 }
                signalLevel = if (rssi != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        wifiManager.calculateSignalLevel(rssi).coerceIn(0, 4)
                    } else {
                        @Suppress("DEPRECATION")
                        WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
                    }
                } else 3

                val rawSsid = wifiInfo.ssid?.trim('"').orEmpty()
                if (rawSsid.isNotBlank() && rawSsid != "<unknown ssid>") {
                    label = rawSsid
                } else if (freqMhz != null) {
                    label = if (freqMhz >= 4900) "Wi-Fi 5GHz" else "Wi-Fi 2.4GHz"
                }
            }
        } else if (connectionType == ConnectionType.MOBILE_5G ||
            connectionType == ConnectionType.MOBILE_4G ||
            connectionType == ConnectionType.MOBILE_3G ||
            connectionType == ConnectionType.MOBILE_2G
        ) {
            val carrier = telephonyManager.networkOperatorName.orEmpty().trim()
            if (carrier.isNotBlank()) {
                label = "$carrier • $label"
            }
        }

        return NetworkDetails(
            isConnected = isConnected,
            connectionType = connectionType,
            isVpnActive = isVpn,
            networkLabel = label,
            signalStrengthDbm = rssi,
            signalLevel = signalLevel,
            linkSpeedMbps = linkSpeed,
            frequencyMhz = freqMhz,
            localIp = findLocalIpv4(),
            isMetered = isMetered
        )
    }

    @Suppress("DEPRECATION")
    private fun resolveCellularGeneration(): ConnectionType {
        return runCatching {
            when (telephonyManager.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> ConnectionType.MOBILE_5G
                TelephonyManager.NETWORK_TYPE_LTE -> ConnectionType.MOBILE_4G
                TelephonyManager.NETWORK_TYPE_UMTS,
                TelephonyManager.NETWORK_TYPE_EVDO_0,
                TelephonyManager.NETWORK_TYPE_EVDO_A,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_EVDO_B,
                TelephonyManager.NETWORK_TYPE_EHRPD,
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_TD_SCDMA -> ConnectionType.MOBILE_3G
                TelephonyManager.NETWORK_TYPE_GPRS,
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_CDMA,
                TelephonyManager.NETWORK_TYPE_1xRTT,
                TelephonyManager.NETWORK_TYPE_IDEN,
                TelephonyManager.NETWORK_TYPE_GSM -> ConnectionType.MOBILE_2G
                else -> ConnectionType.MOBILE_4G
            }
        }.getOrDefault(ConnectionType.MOBILE_4G)
    }

    private fun findLocalIpv4(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }
}
