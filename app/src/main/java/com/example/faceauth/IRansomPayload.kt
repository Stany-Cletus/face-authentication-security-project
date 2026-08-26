package com.example.faceauth

import java.io.File

interface IRansomPayload {
    fun performAction(file: File, keyB64: String, ivB64: String, encrypt: Boolean)
}