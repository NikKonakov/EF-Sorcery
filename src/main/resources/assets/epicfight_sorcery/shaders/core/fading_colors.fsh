#version 150

uniform sampler2D Sampler0;
// 0 = all colours, 1 = none.
uniform float Grey;

in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec3 color = texture(Sampler0, texCoord0).rgb;
    vec3 grey = dot(color, vec3(0.30, 0.59, 0.11)) * vec3(0.98, 0.94, 0.94);
    fragColor = vec4(mix(color, grey, Grey), 1.0);
}
