package ru.study.anitrack.di

import javax.inject.Qualifier

/** Квалификатор для IO-диспетчера: подменяется в тестах. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
