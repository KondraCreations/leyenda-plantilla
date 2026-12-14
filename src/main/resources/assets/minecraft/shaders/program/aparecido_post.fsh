#version 150

// Post-proceso de la leyenda.

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Strength;      // 0..1, cercanía de la leyenda o la zona
uniform float Reveal;        // 0..1, rostro descubierto
uniform float Corrupt;       // 0..1, corrupción digital (susto)
uniform float Soft;          // 0..1, fallo amable del glitch (pastel, más leve)
uniform float Time;          // segundos
uniform float Effects;       // efectos de distorsión del jugador (accesibilidad)
uniform float AmbientMode;   // 1 = zona, 0 = leyenda cerca
uniform float ZoneStrength;  // 0..1, fuerza de la zona
uniform float ZoneBlue;      // 0 malva, 1 azul hielo
uniform float ZoneImpact;    // 0..1, golpe al entrar en una zona

in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec2 c = texCoord - 0.5;
    vec2 uv = texCoord;
    float intense = 1.0 - AmbientMode;

    // Ondulación
    float wobble = (Reveal * 0.0035 + intense * Strength * 0.0015) * Effects;
    uv += vec2(sin(uv.y * 22.0 + Time * 2.1), cos(uv.x * 17.0 + Time * 1.7)) * wobble;

    // Intensidad de zona
    float zoneAmt = AmbientMode * clamp(ZoneStrength, 0.0, 1.0);
    // Ondulación de bordes
    float edgeWave = smoothstep(0.25, 0.75, length(texCoord - 0.5));
    uv += vec2(sin(uv.y * 31.0 + Time * 1.3), cos(uv.x * 26.0 - Time * 1.1)) * 0.0030 * zoneAmt * edgeWave * Effects;

    // Corrupción
    float cor = clamp(Corrupt, 0.0, 1.0);
    float tick = floor(Time * 20.0);
    float split = 0.0;
    if (cor > 0.0) {
        // Desplazamiento por bandas
        float band = floor(uv.y * 28.0);
        float hit = step(1.0 - 0.55 * cor, hash(vec2(band, tick)));
        // Modo suave
        float gentle = mix(1.0, 0.22, Soft);
        uv.x += (hash(vec2(band, tick + 7.0)) - 0.5) * 0.30 * cor * hit * Effects * gentle;
        // Temblor
        uv += (vec2(hash(vec2(tick, 1.0)), hash(vec2(tick, 2.0))) - 0.5) * 0.025 * cor * Effects * gentle;
        // Macrobloques
        vec2 cells = vec2(36.0, 20.0);
        float blockHit = step(1.0 - 0.20 * cor * gentle, hash(floor(uv * cells) + tick));
        vec2 coarse = (floor(uv * vec2(9.0, 5.0)) + 0.5) / vec2(9.0, 5.0);
        uv = mix(uv, coarse, blockHit * Effects);
        // Separación de canales RGB
        split = (0.012 + 0.035 * hash(vec2(tick, 3.0))) * cor * Effects * gentle;
    }

    // Aberración cromática en los bordes
    float r2 = dot(c, c);
    float chroma = Strength * Effects * mix(0.35, 1.0, intense);
    vec2 shift = c * r2 * (0.010 + 0.018 * Reveal) * chroma + vec2(split, 0.0);
    vec3 color = vec3(
        texture(DiffuseSampler, uv + shift).r,
        texture(DiffuseSampler, uv).g,
        texture(DiffuseSampler, uv - shift).b
    );

    // Desaturar y teñir
    float lum = dot(color, vec3(0.299, 0.587, 0.114));
    // Desaturación de zona
    color = mix(color, vec3(lum), 0.36 * zoneAmt);
    vec3 tint = mix(vec3(0.80, 0.74, 0.94), vec3(0.96, 0.62, 0.66), Reveal);
    tint *= mix(vec3(1.0), mix(vec3(0.92, 0.86, 1.02), vec3(0.88, 1.01, 1.12), ZoneBlue), AmbientMode);
    color = mix(color, vec3(lum) * tint, Strength * (0.6 + 0.3 * Reveal));

    // Contraste aplastado y negros lavados
    color = mix(color, color * color * 1.3 + 0.015, Strength * 0.3);

    // Escena apagada por zona
    color *= mix(1.0, 0.85, zoneAmt);
    // Piso de negros en zona
    vec3 base = texture(DiffuseSampler, texCoord).rgb;
    color = mix(color, max(color, base * 0.6), zoneAmt);

    // Viñeta que respira (la de la leyenda)
    float breath = 0.5 + 0.5 * sin(Time * 0.9);
    float d = length(c * vec2(1.25, 1.0)) + breath * 0.03 * Strength;
    float vignette = 1.0 - smoothstep(0.22 - 0.08 * Reveal, 0.85, d);
    color *= mix(1.0, vignette, Strength * (0.75 + 0.2 * Reveal) * intense);
    // Viñeta de zona
    color *= 1.0 - 0.55 * zoneAmt * smoothstep(0.35, 0.78, d);

    // Bordes
    float edge = smoothstep(0.12, 0.65, length(c));
    vec3 edgeTint = mix(vec3(0.55, 0.45, 0.65), vec3(0.76, 0.86, 0.95), ZoneBlue);
    color = mix(color, edgeTint, edge * AmbientMode * Strength * 0.14);

    // Grano de película
    float grain = hash(floor(texCoord * OutSize / 2.0) + floor(Time * 24.0)) - 0.5;
    color += grain * mix(0.06, 0.045, AmbientMode) * Strength * Effects;

    // Líneas de escaneo finas
    float scan = sin(uv.y * OutSize.y * 0.7) * 0.008;
    color += scan * (intense + zoneAmt) * Strength * Effects;

    if (cor > 0.0) {
        // Cuantización
        float levels = mix(mix(256.0, 4.0, cor), mix(256.0, 18.0, cor), Soft);
        color = floor(color * levels + 0.5) / levels;
        // Escaneo y estática
        color *= 1.0 - mix(0.28, 0.08, Soft) * cor * (0.5 + 0.5 * sin(texCoord.y * OutSize.y * 1.6));
        color += (hash(floor(texCoord * OutSize) + Time) - 0.5) * mix(0.40, 0.08, Soft) * cor;
        // Destellos y fotogramas negros
        float flash = step(0.92, hash(vec2(tick, 31.0))) * cor * Effects * (1.0 - Soft);
        color = mix(color, vec3(1.0) - color, flash);
        float dark = step(0.96, hash(vec2(tick, 53.0))) * cor * Effects * (1.0 - Soft);
        color *= 1.0 - dark;
        // Paleta pastel
        float pick = hash(vec2(floor(uv.y * 14.0), tick + 3.0));
        vec3 pastel = pick < 0.34 ? vec3(1.00, 0.74, 0.86) : (pick < 0.67 ? vec3(1.00, 0.90, 0.60) : vec3(0.68, 0.95, 1.00));
        color = mix(color, color * 0.55 + pastel * 0.55, Soft * cor * 0.65);
    }

    // Golpe al entrar en una zona
    if (ZoneImpact > 0.01) {
        vec3 sum = vec3(0.0);
        vec3 weights = vec3(0.0);
        for (int i = 0; i < 6; i++) {
            float u = float(i) / 5.0;
            vec3 w = vec3(1.0 - u, 1.0 - abs(2.0 * u - 1.0), u) + 0.2;
            sum += texture(DiffuseSampler, 0.5 + c * (1.0 - u * 0.05 * ZoneImpact)).rgb * w;
            weights += w;
        }
        vec3 hit = sum / weights;
        float streak = fract(sin(floor(atan(c.y, c.x * 1.6) * 28.0) * 91.7) * 4373.1);
        hit += vec3(0.75, 0.55, 0.95) * smoothstep(0.72, 1.0, streak) * smoothstep(0.18, 0.7, length(c)) * ZoneImpact * 0.3;
        float hitLum = dot(hit, vec3(0.299, 0.587, 0.114));
        hit = mix(hit, vec3(hitLum) * vec3(0.90, 0.84, 1.04), ZoneImpact * 0.4);
        color = mix(color, clamp(hit, 0.0, 1.0), ZoneImpact);
    }

    vec3 original = texture(DiffuseSampler, texCoord).rgb;
    fragColor = vec4(mix(original, color, clamp(max(max(Strength, Corrupt), ZoneImpact), 0.0, 1.0)), 1.0);
}
