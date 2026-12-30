#version 150

// "ZA WARUDO!" time stop filter (see TimeStopFilter.java).
//   0.00 - 0.60 s  a sphere of inverted colors bursts out of the middle of the screen
//   0.60 - 1.15 s  the sphere collapses again; the world it leaves behind is frozen in faded sepia
//   ...            the frozen world stays sepia
//   last 0.60 s    colors flow back as time moves again

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Progress; // seconds since time stopped
uniform float Duration; // seconds until time moves again

in vec2 texCoord;

out vec4 fragColor;

const float EXPAND = 0.6;
const float COLLAPSE = 0.55;
const float RESUME = 0.6;
const float MAX_RADIUS = 1.2; // a little past the screen corners

vec3 frozenPalette(vec3 color, float dist) {
    float luma = dot(color, vec3(0.299, 0.587, 0.114));
    vec3 sepia = luma * vec3(1.1, 0.97, 0.74);
    vec3 faded = mix(sepia, color, 0.15);               // a hint of the original colors survives
    faded = (faded - 0.5) * 1.2 + 0.5;                  // harsher contrast
    return faded * (1.0 - 0.55 * smoothstep(0.4, 1.1, dist)); // dark vignette
}

vec3 negative(vec3 color) {
    return (1.0 - color) * vec3(0.85, 0.72, 1.2);       // violet-tinted negative, like the anime
}

void main() {
    vec2 aspect = vec2(InSize.x / InSize.y, 1.0);
    vec2 offset = (texCoord - 0.5) * aspect;
    float dist = length(offset);

    bool collapsing = Progress > EXPAND;
    float radius;
    if (!collapsing) {
        float k = Progress / EXPAND;
        radius = MAX_RADIUS * (1.0 - (1.0 - k) * (1.0 - k));  // fast burst, slowing down
    } else {
        float k = clamp((Progress - EXPAND) / COLLAPSE, 0.0, 1.0);
        radius = MAX_RADIUS * (1.0 - k * k);                  // slow start, snapping shut
    }
    bool sphere = Progress < EXPAND + COLLAPSE;

    // The sphere's surface bends the picture a little, like a shock wave.
    float edge = sphere ? exp(-pow((dist - radius) * 26.0, 2.0)) : 0.0;
    vec2 direction = dist > 0.0001 ? offset / dist : vec2(0.0);
    vec3 color = texture(DiffuseSampler, texCoord + direction / aspect * edge * 0.025).rgb;

    vec3 result = collapsing ? frozenPalette(color, dist) : color;
    if (sphere && dist < radius)
        result = negative(color);
    result += edge * vec3(0.55, 0.5, 0.65);

    float resume = clamp((Progress - (Duration - RESUME)) / RESUME, 0.0, 1.0);
    result = mix(result, color, resume * resume);

    fragColor = vec4(clamp(result, 0.0, 1.0), 1.0);
}
