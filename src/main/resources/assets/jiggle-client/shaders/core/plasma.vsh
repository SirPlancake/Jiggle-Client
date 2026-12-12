#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec2 UV0;

out vec2 surface;
out float phase;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    float aspect = abs(ProjMat[1][1] / ProjMat[0][0]);
    surface = gl_Position.xy * vec2(aspect, 1.0);

    phase = UV0.x * 6.28318530718;
}
