#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 surface;
layout(location = 1) in float phase;

layout(location = 0) out vec4 fragColor;

const vec3 NIGHT = vec3(0.035, 0.024, 0.094);
const vec3 BLUE = vec3(0.231, 0.510, 0.965);
const vec3 PURPLE = vec3(0.659, 0.333, 0.969);

void main() {
    vec2 point = surface * 1.7;
    point += 0.45 * vec2(sin(point.y * 1.7 + phase * 3.0), cos(point.x * 1.5 - phase * 2.0));

    float wave = sin(point.x * 1.3 + phase * 4.0)
        + sin(point.y * 1.6 - phase * 3.0)
        + sin((point.x + point.y) * 1.1 + phase * 2.0)
        + sin(length(point + vec2(sin(phase * 2.0), cos(phase * 3.0))) * 2.1 - phase * 5.0);

    float hue = 0.5 + 0.5 * sin(wave * 1.3 + point.x * 0.4);
    float glow = 0.5 + 0.5 * sin(wave * 1.9 + 1.0);
    vec3 color = mix(NIGHT, mix(BLUE, PURPLE, hue), 0.12 + 0.68 * glow * glow);
    color *= 1.0 - 0.16 * dot(surface * 0.7, surface * 0.7);

    fragColor = vec4(color, 1.0);
}