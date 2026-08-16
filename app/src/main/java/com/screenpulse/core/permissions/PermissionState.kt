package com.screenpulse.core.permissions

sealed class PermissionState {
    object Granted : PermissionState()
    object Denied : PermissionState()
    object NotDetermined : PermissionState()
    object Restricted : PermissionState()
}