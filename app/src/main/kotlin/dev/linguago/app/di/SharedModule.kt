package dev.linguago.app.di

import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Módulo Koin compartido de la migración a KMP (Fase 1, ADR-060): aquí se
 * registrarán los `core` a medida que dejen Hilt. Vacío por ahora; Hilt
 * sigue siendo el grafo principal hasta la Fase 4.
 */
public val sharedModule: Module = module { }
