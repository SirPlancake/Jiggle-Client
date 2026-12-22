#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 surface;
layout(location = 1) in vec2 texCoord;
layout(location = 2) in float phase;
layout(location = 3) in float opacity;

layout(location = 0) out vec4 fragColor;

const vec3 BLUE = vec3(0.231, 0.510, 0.965);
const vec3 PURPLE = vec3(0.659, 0.333, 0.969);

void main() {
#ifdef IS_GRAYSCALE
    float coverage = texture(Sampler0, texCoord).r;
#else
    float coverage = texture(Sampler0, texCoord).a;
#endif
    float alpha = coverage * opacity;
    if (alpha < 0.1) {
        discard;
    }

    vec2 point = surface * 9.0;
    point += 0.45 * vec2(sin(point.y * 1.7 + phase * 22.0), cos(point.x * 1.5 - phase * 17.0));

    float wave = sin(point.x * 1.3 - phase * 26.0)
        + sin(point.y * 1.6 - phase * 19.0)
        + sin((point.x + point.y) * 1.1 + phase * 14.0);

    float hue = 0.5 + 0.5 * sin(point.x * 2.2 + wave * 0.9 - phase * 30.0);
    float glow = 0.5 + 0.5 * sin(point.x * 1.4 + wave - phase * 21.0);
    vec3 color = mix(mix(BLUE, PURPLE, smoothstep(0.15, 0.85, hue)), vec3(1.0), 0.04 + 0.5 * glow * glow * glow);

    fragColor = vec4(color, alpha);
}