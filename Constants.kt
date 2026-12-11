package com.example.engcalc

data class PhysConst(
    val name: String,
    val symbol: String,
    val value: String,
    val unit: String,
)

val PHYSICAL_CONSTANTS = listOf(
    PhysConst("Speed of light", "c", "299792458", "m/s"),
    PhysConst("Planck constant", "h", "6.62607015E-34", "J·s"),
    PhysConst("Reduced Planck constant", "ħ", "1.054571817E-34", "J·s"),
    PhysConst("Elementary charge", "e", "1.602176634E-19", "C"),
    PhysConst("Boltzmann constant", "k", "1.380649E-23", "J/K"),
    PhysConst("Avogadro constant", "N_A", "6.02214076E23", "1/mol"),
    PhysConst("Gas constant", "R", "8.314462618", "J/(mol·K)"),
    PhysConst("Gravitational constant", "G", "6.6743E-11", "m³/(kg·s²)"),
    PhysConst("Standard gravity", "g", "9.80665", "m/s²"),
    PhysConst("Vacuum permittivity", "ε₀", "8.8541878128E-12", "F/m"),
    PhysConst("Vacuum permeability", "μ₀", "1.25663706212E-6", "H/m"),
    PhysConst("Electron mass", "mₑ", "9.1093837015E-31", "kg"),
    PhysConst("Proton mass", "mₚ", "1.67262192369E-27", "kg"),
    PhysConst("Stefan–Boltzmann constant", "σ", "5.670374419E-8", "W/(m²·K⁴)"),
    PhysConst("Faraday constant", "F", "96485.33212", "C/mol"),
    PhysConst("Standard atmosphere", "atm", "101325", "Pa"),
    PhysConst("Zero Celsius", "T₀", "273.15", "K"),
)
