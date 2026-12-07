package com.github.kr328.clash.service.remote

import com.github.kr328.clash.service.model.Profile
import com.github.kr328.kaidl.BinderInterface
import java.util.*

/** A native VPN file that the service converts into a local profile (D-665, D-671). */
enum class NativeFile { WireGuard, OpenVPN }

@BinderInterface
interface IProfileManager {
    suspend fun create(type: Profile.Type, name: String, source: String = "", ageSecretKey: String? = null): UUID

    /**
     * Создаёт профиль из набора ссылок протоколов (D-17): человек вставил `vless://…`
     * или подписку в base64, скачивать нечего.
     *
     * Конвертация идёт здесь, а не в интерфейсе, намеренно: она делается ядром, а ядро
     * живёт в процессе службы. Тронуть его из процесса интерфейса — значит загрузить туда
     * libclash.so целиком и потерять смысл разделения процессов (FACTS.md, F-5).
     *
     * The text comes as a file at [path], which the caller writes and deletes: the arguments of a
     * command are one Binder transaction, and a list over about 520,000 characters did not fit
     * into it (F-268).
     */
    suspend fun createFromContent(name: String, path: String): UUID
    suspend fun clone(uuid: UUID): UUID
    /**
     * With [native], a new file draft contains that native VPN file's text. [username] and [password] answer an OpenVPN
     * file's `auth-user-pass` without an inline block (D-671).
     */
    suspend fun commit(
        uuid: UUID,
        callback: IFetchObserver? = null,
        native: NativeFile? = null,
        username: String = "",
        password: String = "",
    )
    suspend fun release(uuid: UUID)
    suspend fun delete(uuid: UUID)
    suspend fun patch(uuid: UUID, name: String, source: String, interval: Long, followProvider: Boolean, ageSecretKey: String?)
    suspend fun update(uuid: UUID)

    /**
     * The config editor's save: the file at [path], which the caller writes on the same storage, takes the place of
     * [uuid]'s config under the lock its updates publish under (D-643).
     */
    suspend fun saveConfig(uuid: UUID, path: String)

    /**
     * Chooses the configuration template of a URL subscription, "" — its own config. Rebuilt from the kept download
     * where there is one, downloaded otherwise; the choice is stored only with a config that passed the core's check.
     * Throws the reason on failure: then the profile and the previous choice stay.
     */
    suspend fun setTemplate(uuid: UUID, template: String, callback: IFetchObserver? = null)
    suspend fun queryByUUID(uuid: UUID): Profile?
    suspend fun queryAll(): List<Profile>
    suspend fun queryActive(): Profile?
    suspend fun hasImported(): Boolean
    suspend fun setActive(profile: Profile)
}
