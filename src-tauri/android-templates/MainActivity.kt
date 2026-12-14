package com.voidechoes7.cipherkeys

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class MainActivity : TauriActivity() {
  private var appWebView: WebView? = null
  @Volatile
  private var pendingExportContent: String? = null
  @Volatile
  private var pendingCreateFileName: String = "CipherKeys_Vault.ckeys"

  private val createBackupLauncher = registerForActivityResult(
    ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    val content = pendingExportContent
    pendingExportContent = null
    if (uri == null || content == null) return@registerForActivityResult
    try {
      contentResolver.openOutputStream(uri)?.use { out ->
        out.write(content.toByteArray(Charsets.UTF_8))
        out.flush()
      }
    } catch (_: Exception) {
      // Handled gracefully; local encrypted copy is already saved inside app exports.
    }
  }

  private val openDocumentTreeLauncher = registerForActivityResult(
    ActivityResultContracts.OpenDocumentTree()
  ) { treeUri: Uri? ->
    if (treeUri == null) {
      dispatchFolderPicked(null, null)
      return@registerForActivityResult
    }
    try {
      val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      try {
        contentResolver.takePersistableUriPermission(treeUri, takeFlags)
      } catch (_: Exception) {
        // Non-persistable providers still grant transient permission for the session.
      }
      val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
      val fileName = pendingCreateFileName.ifBlank { "CipherKeys_Vault.ckeys" }
      val createdUri = DocumentsContract.createDocument(
        contentResolver,
        parentDocUri,
        "application/octet-stream",
        fileName
      )
      if (createdUri != null) {
        dispatchFolderPicked(createdUri.toString(), null)
      } else {
        dispatchFolderPicked(null, "No se pudo crear el archivo en la carpeta seleccionada.")
      }
    } catch (e: Exception) {
      dispatchFolderPicked(null, e.message ?: "Error al seleccionar carpeta en Android.")
    }
  }

  private fun dispatchFolderPicked(path: String?, error: String?) {
    val payload = JSONObject().apply {
      put("path", path ?: JSONObject.NULL)
      put("error", error ?: JSONObject.NULL)
    }.toString()
    runOnUiThread {
      appWebView?.evaluateJavascript(
        "window.dispatchEvent(new CustomEvent('cipherpass-native-folder-picked', { detail: $payload }));",
        null
      )
    }
  }

  private fun isTrustedWebViewOrigin(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val uri = try {
      Uri.parse(url)
    } catch (_: Exception) {
      return false
    }
    val scheme = uri.scheme?.lowercase() ?: return false
    val host = uri.host?.lowercase() ?: ""
    return (scheme == "https" && host == "tauri.localhost") ||
      (scheme == "http" && host == "tauri.localhost") ||
      (scheme == "tauri" && host == "localhost")
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Unconditional FLAG_SECURE: blocks screenshots, screen recordings, and Recent Apps thumbnails.
    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
  }

  override fun onWebViewCreate(webView: WebView) {
    super.onWebViewCreate(webView)
    appWebView = webView
    webView.addJavascriptInterface(AndroidKeystoreBridge(), "CipherKeysKeystore")
  }

  /**
   * Hardware-backed Android Keystore AES-256-GCM device-pepper wrapper.
   * Combines with the user's Argon2id Master Passphrase via HKDF-SHA256 inside Rust so
   * decrypting a device-bound local vault requires BOTH the Android Keystore hardware key
   * AND the user's passphrase (never biometrics alone).
   */
  inner class AndroidKeystoreBridge {
    private val keystoreAlias = "cipherkeys_hw_aes256_v1"
    private val prefsName = "cipherkeys_keystore_seal"
    private val prefIvKey = "pepper_iv_b64"
    private val prefCtKey = "pepper_ct_b64"

    private fun getOrCreateKeystoreSecretKey(): SecretKey {
      val ks = KeyStore.getInstance("AndroidKeyStore")
      ks.load(null)
      if (ks.containsAlias(keystoreAlias)) {
        val existing = ks.getKey(keystoreAlias, null)
        if (existing is SecretKey) return existing
      }
      val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
      val spec = KeyGenParameterSpec.Builder(
        keystoreAlias,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setRandomizedEncryptionRequired(true)
        .build()
      keyGen.init(spec)
      return keyGen.generateKey()
    }

    @JavascriptInterface
    fun isHardwareKeystoreAvailable(): Boolean {
      return try {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        true
      } catch (_: Exception) {
        false
      }
    }

    @JavascriptInterface
    fun hasDevicePepper(): Boolean {
      return try {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        !prefs.getString(prefCtKey, null).isNullOrBlank()
      } catch (_: Exception) {
        false
      }
    }

    @JavascriptInterface
    fun getOrCreateDevicePepper(): String {
      return try {
        var trusted = false
        val latch = CountDownLatch(1)
        runOnUiThread {
          trusted = isTrustedWebViewOrigin(appWebView?.url)
          latch.countDown()
        }
        latch.await(2, TimeUnit.SECONDS)
        if (!trusted) return ""

        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val existingIv = prefs.getString(prefIvKey, null)
        val existingCt = prefs.getString(prefCtKey, null)
        val key = getOrCreateKeystoreSecretKey()

        if (!existingIv.isNullOrBlank() && !existingCt.isNullOrBlank()) {
          val cipher = Cipher.getInstance("AES/GCM/NoPadding")
          val iv = Base64.decode(existingIv, Base64.NO_WRAP)
          val ct = Base64.decode(existingCt, Base64.NO_WRAP)
          cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
          val plain = cipher.doFinal(ct)
          val b64 = Base64.encodeToString(plain, Base64.NO_WRAP)
          plain.fill(0)
          return b64
        }

        val pepper = ByteArray(32)
        SecureRandom().nextBytes(pepper)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val ct = cipher.doFinal(pepper)
        val iv = cipher.iv
        prefs.edit()
          .putString(prefIvKey, Base64.encodeToString(iv, Base64.NO_WRAP))
          .putString(prefCtKey, Base64.encodeToString(ct, Base64.NO_WRAP))
          .apply()
        val b64 = Base64.encodeToString(pepper, Base64.NO_WRAP)
        pepper.fill(0)
        b64
      } catch (_: Exception) {
        ""
      }
    }

    @JavascriptInterface
    fun saveEncryptedBackup(fileName: String, content: String): Boolean {
      return try {
        val cleanName = fileName
          .trim()
          .replace("/", "_")
          .replace("\\", "_")
          .take(120)
          .ifEmpty { "CipherKeys_Backup.ckeys" }
        pendingExportContent = content
        runOnUiThread {
          if (!isTrustedWebViewOrigin(appWebView?.url)) {
            pendingExportContent = null
            return@runOnUiThread
          }
          createBackupLauncher.launch(cleanName)
        }
        true
      } catch (_: Exception) {
        pendingExportContent = null
        false
      }
    }

    @JavascriptInterface
    fun pickNativeFolder(defaultFileName: String): Boolean {
      return try {
        val cleanName = defaultFileName
          .trim()
          .replace("/", "_")
          .replace("\\", "_")
          .take(120)
          .ifEmpty { "CipherKeys_Vault.ckeys" }
        pendingCreateFileName = cleanName
        runOnUiThread {
          if (!isTrustedWebViewOrigin(appWebView?.url)) {
            dispatchFolderPicked(null, "Origen no confiable.")
            return@runOnUiThread
          }
          openDocumentTreeLauncher.launch(null)
        }
        true
      } catch (_: Exception) {
        false
      }
    }
  }
}
