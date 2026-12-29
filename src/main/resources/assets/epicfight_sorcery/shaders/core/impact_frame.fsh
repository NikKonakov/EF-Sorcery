#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

#moj_import <epicfight_sorcery:figures.glsl>

// Where the blow has met him in the picture.
uniform vec2 Center;
// How far the picture reaches round it, as a share of the height of the screen.
uniform float Reach;
// Another number is another row of points round it.
uniform float Luck;
// Its two tones.
uniform vec3 Paper;
uniform vec3 Ink;

in vec2 texCoord0;

out vec4 fragColor;

float mixed(float number) {
    return fract(sin(number * 12.9898 + Luck * 78.233) * 43758.5453);
}

void main() {
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec3 color = texture(Sampler0, texCoord0).rgb;
    vec2 away = (texCoord0 - Center) * vec2(size.x / size.y, 1.0);
    float far = length(away);
    // Its edge is hard and runs out into points.
    float turn = (atan(away.y, away.x) + 3.14159) / 6.28318 * 26.0;
    float point = floor(turn);
    float inPoint = 1.0 - abs(fract(turn) - 0.5) * 2.0;
    float edge = Reach * (0.62 + 0.38 * mixed(point) * inPoint);
    if (far > edge) {
        fragColor = vec4(color, 1.0);
        return;
    }
    vec3 shown = Paper;
    if (isFigure(texCoord0)) {
        shown = (color.r + color.g + color.b) / 3.0 > 0.62 ? Paper : Ink;
    } else {
        // Strokes of ink on the paper point at the blow.
        float stroke = floor(turn * 3.0);
        bool isStroke = mixed(stroke + 0.5) < 0.30 && far > Reach * (0.34 + 0.35 * mixed(stroke + 0.7));
        vec2 step = vec2(max(2.0, size.y / 300.0)) / size;
        bool beside = isFigure(texCoord0 + vec2(step.x, 0.0)) || isFigure(texCoord0 - vec2(step.x, 0.0))
            || isFigure(texCoord0 + vec2(0.0, step.y)) || isFigure(texCoord0 - vec2(0.0, step.y));
        shown = isStroke && !beside ? Ink : Paper;
    }
    fragColor = vec4(shown, 1.0);
}
