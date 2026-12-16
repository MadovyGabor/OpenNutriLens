package com.mgdevlab.opennutrilens.core.domain.error

/**
 * Marker interface for all typed domain, I/O, and network errors across OpenNutriLens features.
 *
 * Feature-specific error enums or sealed hierarchies should implement this interface instead of
 * throwing exceptions for expected failure paths.
 */
interface Error
