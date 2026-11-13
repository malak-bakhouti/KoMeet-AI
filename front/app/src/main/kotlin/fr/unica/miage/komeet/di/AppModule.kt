package fr.unica.miage.komeet.di

import fr.unica.miage.komeet.ui.chat.*
import fr.unica.miage.komeet.data.repository.ChatRepository
import fr.unica.miage.komeet.data.local.SessionDataStore
import fr.unica.miage.komeet.data.remote.KoMeetRemoteSource
import fr.unica.miage.komeet.data.remote.createKtorClient
import fr.unica.miage.komeet.data.repository.AuthRepository
import fr.unica.miage.komeet.data.repository.AuthRepositoryImpl
import fr.unica.miage.komeet.data.repository.ProfileRepository
import fr.unica.miage.komeet.data.repository.ProfileRepositoryImpl
import fr.unica.miage.komeet.ui.auth.LoginViewModel
import fr.unica.miage.komeet.ui.auth.RegisterViewModel
import fr.unica.miage.komeet.ui.discovery.DiscoveryViewModel
import fr.unica.miage.komeet.ui.favorites.FavoritesViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { SessionDataStore(androidContext()) }

    single { createKtorClient(get()) }

    single { KoMeetRemoteSource(get()) }

    single<AuthRepository> {
        AuthRepositoryImpl(get(), get(), get())
    }

    single<ProfileRepository> {
        ProfileRepositoryImpl(get())
    }

    viewModel { LoginViewModel(get()) }
    viewModel { RegisterViewModel(get()) }
    viewModel { DiscoveryViewModel(get(), get(), get()) }
    viewModel { FavoritesViewModel(get()) }
    single { ChatRepository(get()) }
    viewModel { ChatViewModel(get()) }
    viewModel { ConversationsViewModel(get()) }
}