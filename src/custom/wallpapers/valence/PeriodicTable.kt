// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.valence

/** A place in the periodic table: rows 0 to 6 hold the periods, rows 8 and 9 the f-block. */
internal data class Cell(val row: Int, val column: Int)

/** What sits at a place in the table, as valence.agsl tells it from the alpha of uCells. */
internal enum class CellKind(val alpha: Int, val shaderName: String) {
    ELEMENT(alpha = 128, shaderName = "CELL_ELEMENT"),
    GROUP_17(alpha = 255, shaderName = "CELL_GROUP_17"),
}

/** An element with the atomic number [z] and the place it sits at in the table. */
internal data class Element(val z: Int, val symbol: String, val cell: Cell) {
    val kind
        get() = if (cell.column == GROUP_17_COLUMN && cell.row in PERIOD_ROWS) CellKind.GROUP_17
        else CellKind.ELEMENT
}

/** The atomic weight a tile shows. */
internal sealed interface AtomicWeight {
    /** The abridged standard atomic weight. */
    data class Standard(val value: String) : AtomicWeight

    /** The mass number of the longest-lived isotope, for an element without a standard weight. */
    data class LongestLivedIsotope(val massNumber: Int) : AtomicWeight
}

/** An element of group 17 with the atomic weight its tile shows. */
internal data class Group17Element(val element: Element, val weight: AtomicWeight)

/** The 118 elements in the long form of the periodic table, with the f-block below the table. */
internal object PeriodicTable {
    const val ROWS = 10
    const val COLUMNS = 18

    val elements: List<Element> =
        LAYOUT.flatMap(Span::cells)
            .also { require(it.size == SYMBOLS.size) { "The layout has ${it.size} places" } }
            .zip(SYMBOLS)
            .mapIndexed { i, (cell, symbol) -> Element(z = i + 1, symbol, cell) }

    /** Fluorine to tennessine, from the top of group 17 down. */
    val group17: List<Group17Element> =
        elements
            .filter { it.kind == CellKind.GROUP_17 }
            .also { require(it.size == GROUP_17_WEIGHTS.size) { "Group 17 has ${it.size}" } }
            .zip(GROUP_17_WEIGHTS, ::Group17Element)
}

private const val GROUP_17_COLUMN = 16
private val PERIOD_ROWS = 0..6

/** [length] places side by side in [row], from [firstColumn] on. */
private data class Span(val row: Int, val firstColumn: Int, val length: Int) {
    fun cells() = (firstColumn until firstColumn + length).map { Cell(row, it) }
}

// The places of the elements in the order of their atomic numbers, period by period. Periods 6
// and 7 put 15 elements into the f-block rows between their second and third element.
private val LAYOUT =
    listOf(
        Span(row = 0, firstColumn = 0, length = 1),
        Span(row = 0, firstColumn = 17, length = 1),
        Span(row = 1, firstColumn = 0, length = 2),
        Span(row = 1, firstColumn = 12, length = 6),
        Span(row = 2, firstColumn = 0, length = 2),
        Span(row = 2, firstColumn = 12, length = 6),
        Span(row = 3, firstColumn = 0, length = 18),
        Span(row = 4, firstColumn = 0, length = 18),
        Span(row = 5, firstColumn = 0, length = 2),
        Span(row = 8, firstColumn = 2, length = 15),
        Span(row = 5, firstColumn = 3, length = 15),
        Span(row = 6, firstColumn = 0, length = 2),
        Span(row = 9, firstColumn = 2, length = 15),
        Span(row = 6, firstColumn = 3, length = 15),
    )

// The symbols by atomic number and the abridged standard atomic weights, as the IUPAC Commission
// on Isotopic Abundances and Atomic Weights lists them in "Abridged Standard Atomic Weights 2024",
// https://www.ciaaw.org/abridged-atomic-weights.htm, checked on 2026-11-07. Astatine and
// tennessine have no standard atomic weight there; their longest-lived isotopes are 210At
// (8.1 h) and 294Ts (51 ms).
private val GROUP_17_WEIGHTS =
    listOf(
        AtomicWeight.Standard("18.998"),
        AtomicWeight.Standard("35.45"),
        AtomicWeight.Standard("79.904"),
        AtomicWeight.Standard("126.90"),
        AtomicWeight.LongestLivedIsotope(210),
        AtomicWeight.LongestLivedIsotope(294),
    )

private val SYMBOLS =
    listOf(
        "H", "He", "Li", "Be", "B", "C", "N", "O", "F", "Ne",
        "Na", "Mg", "Al", "Si", "P", "S", "Cl", "Ar", "K", "Ca",
        "Sc", "Ti", "V", "Cr", "Mn", "Fe", "Co", "Ni", "Cu", "Zn",
        "Ga", "Ge", "As", "Se", "Br", "Kr", "Rb", "Sr", "Y", "Zr",
        "Nb", "Mo", "Tc", "Ru", "Rh", "Pd", "Ag", "Cd", "In", "Sn",
        "Sb", "Te", "I", "Xe", "Cs", "Ba", "La", "Ce", "Pr", "Nd",
        "Pm", "Sm", "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb",
        "Lu", "Hf", "Ta", "W", "Re", "Os", "Ir", "Pt", "Au", "Hg",
        "Tl", "Pb", "Bi", "Po", "At", "Rn", "Fr", "Ra", "Ac", "Th",
        "Pa", "U", "Np", "Pu", "Am", "Cm", "Bk", "Cf", "Es", "Fm",
        "Md", "No", "Lr", "Rf", "Db", "Sg", "Bh", "Hs", "Mt", "Ds",
        "Rg", "Cn", "Nh", "Fl", "Mc", "Lv", "Ts", "Og",
    )
