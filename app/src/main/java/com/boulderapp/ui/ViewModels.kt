package com.boulderapp.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.boulderapp.data.Begehung
import com.boulderapp.data.BegehungMitBoulder
import com.boulderapp.data.Boulder
import com.boulderapp.data.BoulderRepository
import com.boulderapp.data.GradCount
import com.boulderapp.data.GradSystem
import com.boulderapp.data.GradStufe
import com.boulderapp.data.Halle
import com.boulderapp.data.HalleMitCount
import com.boulderapp.data.MonatCount
import com.boulderapp.data.TopBoulder
import com.boulderapp.data.Totals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

fun <T : ViewModel> factoryOf(creator: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
    }

class BoulderListViewModel(private val repo: BoulderRepository) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _nurAktive = MutableStateFlow(true)
    val nurAktive: StateFlow<Boolean> = _nurAktive.asStateFlow()
    val boulder: StateFlow<List<Boulder>> = _query
        .combine(_nurAktive) { q, na -> q to na }
        .flatMapLatest { (q, na) -> if (q.isBlank()) repo.allBoulder(na) else repo.searchBoulder(q, na) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun onQuery(q: String) { _query.value = q }
    fun onNurAktive(na: Boolean) { _nurAktive.value = na }
}

class AddBoulderViewModel(private val repo: BoulderRepository, private val editId: Long?) : ViewModel() {
    val existing: StateFlow<Boulder?> =
        if (editId != null) {
            repo.boulderById(editId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        } else {
            MutableStateFlow(null)
        }

    val hallen: StateFlow<List<Halle>> = repo.hallen()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _halleName = MutableStateFlow("")
    val gewaehlteHalle: StateFlow<Halle?> = _halleName
        .flatMapLatest { n ->
            if (n.isBlank()) MutableStateFlow<Halle?>(null) else repo.halleByName(n)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun onHalleGeaendert(name: String) { _halleName.value = name }

    fun addHalleMitSystem(
        name: String,
        system: GradSystem,
        stufen: List<GradStufe>,
        onAdded: (String) -> Unit
    ) = viewModelScope.launch {
        val h = repo.addHalleMitSystem(name, system, stufen)
        onAdded(h.name)
    }

    fun save(b: Boulder, isEdit: Boolean, onDone: () -> Unit) = viewModelScope.launch {
        if (isEdit) repo.updateBoulder(b) else repo.insertBoulder(b)
        onDone()
    }

    suspend fun saveBitmap(bitmap: Bitmap): String = repo.saveBitmap(bitmap)
    suspend fun saveUri(uri: Uri): String? = repo.saveUri(uri)
    suspend fun fotoLoeschen(pfad: String?) {
        if (pfad != null) repo.deleteFoto(pfad)
    }
}

class HallenViewModel(private val repo: BoulderRepository) : ViewModel() {

    val hallen: StateFlow<List<HalleMitCount>> = repo.hallenMitCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // h == null => neue Halle anlegen, sonst bestehende aktualisieren (Name + System)
    fun save(
        h: Halle?,
        name: String,
        system: GradSystem,
        stufen: List<GradStufe>,
        onResult: (Boolean) -> Unit
    ) = viewModelScope.launch {
        val ok = if (h == null) {
            repo.addHalleMitSystem(name, system, stufen)
            true
        } else {
            repo.updateHalle(h, name, system, stufen)
        }
        onResult(ok)
    }

    fun delete(h: Halle, onResult: (Boolean) -> Unit) = viewModelScope.launch {
        onResult(repo.deleteHalleIfEmpty(h))
    }
}

class BoulderDetailViewModel(private val repo: BoulderRepository, val boulderId: Long) : ViewModel() {
    val boulder: StateFlow<Boulder?> = repo.boulderById(boulderId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val begehungen = repo.begehungenForBoulder(boulderId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun delete(b: Boulder, onDone: () -> Unit) = viewModelScope.launch {
        repo.deleteBoulder(b)
        onDone()
    }

    fun deaktivieren(b: Boulder, onDone: () -> Unit) = viewModelScope.launch {
        repo.deaktivieren(b)
        onDone()
    }

    fun deleteBegehung(b: Begehung) = viewModelScope.launch { repo.deleteBegehung(b) }
    fun updateBegehung(b: Begehung) = viewModelScope.launch { repo.updateBegehung(b) }
}

class LogbuchViewModel(private val repo: BoulderRepository) : ViewModel() {
    val eintraege: StateFlow<List<BegehungMitBoulder>> = repo.begehungenWithBoulder()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun exportJson(onResult: (String) -> Unit) = viewModelScope.launch {
        onResult(repo.exportJson())
    }
}

class AddBegehungViewModel(private val repo: BoulderRepository, val boulderId: Long) : ViewModel() {
    val boulder: StateFlow<Boulder?> = repo.boulderById(boulderId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun save(b: Begehung, onDone: () -> Unit) = viewModelScope.launch {
        // Begehungen auf inaktive Boulder sind nicht möglich
        if (boulder.value?.aktiv != false) repo.insertBegehung(b)
        onDone()
    }
}

class StatistikViewModel(private val repo: BoulderRepository) : ViewModel() {
    val proGrad: StateFlow<List<GradCount>> = repo.countPerGrad()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val totals: StateFlow<Totals?> = repo.totals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val proMonat: StateFlow<List<MonatCount>> = repo.perMonth()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val top: StateFlow<List<TopBoulder>> = repo.topByVersuche()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
