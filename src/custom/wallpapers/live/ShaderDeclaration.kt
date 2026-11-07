// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.graphics.RuntimeShader
import android.graphics.Shader

/** A declaration ShaderRenderer puts in front of the shader text, its value coming from Kotlin. */
internal sealed interface ShaderDeclaration {
    /** The declaration as AGSL. */
    val text: String

    /** Sets what the declaration needs on [shader] once it is compiled. */
    fun applyTo(shader: RuntimeShader) {}

    data class UniformArray(val type: String, val name: String, val size: Int) : ShaderDeclaration {
        override val text
            get() = "uniform $type $name[$size];"
    }

    data class IntConstant(val name: String, val value: Int) : ShaderDeclaration {
        override val text
            get() = "const int $name = $value;"
    }

    data class FloatConstant(val name: String, val value: Double) : ShaderDeclaration {
        override val text
            get() = "const float $name = ${value.toAgsl()};"
    }

    data class Vec2Constant(val name: String, val x: Double, val y: Double) : ShaderDeclaration {
        override val text
            get() = "const vec2 $name = vec2(${x.toAgsl()}, ${y.toAgsl()});"
    }

    /** A child shader the shader samples through `name.eval(coordinates)`. */
    data class ChildShader(val name: String, val shader: Shader) : ShaderDeclaration {
        override val text
            get() = "uniform shader $name;"

        override fun applyTo(shader: RuntimeShader) = shader.setInputShader(name, this.shader)
    }
}

// Written out in full, as AGSL reads no exponent such as the 1.0E-5 of toString().
private fun Double.toAgsl() = toBigDecimal().toPlainString()
