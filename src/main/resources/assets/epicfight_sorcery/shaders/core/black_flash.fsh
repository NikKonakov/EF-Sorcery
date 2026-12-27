#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

// From a place in the picture and its distance to a place in the world, seen from the camera.
uniform mat4 ToWorld;
// The boxes of the two fighters, seen from the camera: what stands in them is a figure, all else is the world.
uniform vec3 OneLow;
uniform vec3 OneHigh;
uniform vec3 OtherLow;
uniform vec3 OtherHigh;
// Where the blow has met him in the picture.
uniform vec2 Center;
// 0 = black figures on paper, 1 = pale figures on black, 2 and more = the grey world, one more for each new picture.
uniform float Look;
// 1 = the world changes too, 0 = only the two do.
uniform float World;
// 0 = as the blow left it, 1 = everything has its colours again.
uniform float Back;
// How strong the lines are that run toward the place of the blow.
uniform float Lines;

in vec2 texCoord0;

out vec4 fragColor;

bool isIn(vec3 place, vec3 low, vec3 high) {
    return all(greaterThan(place, low)) && all(lessThan(place, high));
}

// 0 = the world, 1 = the one who is struck, 2 = the one who strikes.
int figureAt(vec2 at) {
    float far = texture(Sampler1, at).r;
    if (far >= 1.0) {
        return 0;
    }
    vec4 place = ToWorld * vec4(vec3(at, far) * 2.0 - 1.0, 1.0);
    vec3 here = place.xyz / place.w;
    bool one = isIn(here, OneLow, OneHigh);
    bool other = isIn(here, OtherLow, OtherHigh);
    if (one && other) {
        // The boxes reach into each other: he belongs to the nearer middle.
        vec2 toOne = here.xz - 0.5 * (OneLow.xz + OneHigh.xz);
        vec2 toOther = here.xz - 0.5 * (OtherLow.xz + OtherHigh.xz);
        return dot(toOther, toOther) < dot(toOne, toOne) ? 2 : 1;
    }
    return other ? 2 : one ? 1 : 0;
}

bool isFigure(vec2 at) {
    return figureAt(at) > 0;
}

float mixed(float number) {
    return fract(sin(number * 12.9898 + floor(Look) * 78.233) * 43758.5453);
}

void main() {
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec3 color = texture(Sampler0, texCoord0).rgb;
    float grey = (color.r + color.g + color.b) / 3.0;
    int who = figureAt(texCoord0);
    bool figure = who > 0;
    vec3 shown;
    vec3 edge;
    if (Look < 1.0) {
        shown = !figure ? vec3(0.925, 0.902, 0.894) : grey > 0.59 ? vec3(0.588, 0.055, 0.133) : grey > 0.41 ? vec3(0.275, 0.031, 0.078) : vec3(0.039, 0.016, 0.031);
        edge = vec3(0.816, 0.078, 0.173);
    } else if (Look < 2.0) {
        shown = !figure ? vec3(0.031, 0.016, 0.039) : grey > 0.59 ? vec3(1.0, 0.914, 0.886) : grey > 0.41 ? vec3(0.816, 0.078, 0.173)
            : grey > 0.27 ? vec3(0.439, 0.031, 0.110) : vec3(0.157, 0.012, 0.055);
        edge = vec3(1.0, 0.290, 0.267);
    } else {
        // How red it is by itself: that alone keeps its colour.
        float red = clamp((color.r - max(color.g, color.b)) * 2.5, 0.0, 1.0);
        vec3 onlyRed = color.r * vec3(1.0, 0.09, 0.13);
        float far = length((texCoord0 - Center) * vec2(size.x / size.y, 1.0));
        float dark = 0.62 * pow(grey, 1.4) * (1.0 - 0.62 * smoothstep(0.15, 0.95, far));
        // Red light from the place of the blow, and more of it on what is bright.
        vec3 lit = vec3(0.62, 0.03, 0.07) * exp(-far * 4.0) * (0.25 + 0.75 * grey);
        vec3 world = mix(vec3(dark) + lit, onlyRed * 0.8, red);
        // The one who is struck is the lighter one: he stands behind the other.
        vec3 body = mix(vec3(grey * (who == 1 ? 0.52 : 0.20)), onlyRed * 0.6, red);
        shown = figure ? mix(body, color, Back) : mix(color, mix(world, color, Back), World);
        edge = mod(floor(Look), 2.0) < 0.5 ? vec3(1.0, 0.290, 0.267) : vec3(1.0, 0.914, 0.886);
    }
    if (!figure) {
        vec2 away = (texCoord0 - Center) * vec2(size.x / size.y, 1.0);
        float sector = floor((atan(away.y, away.x) + 3.14159) * 20.0);
        if (mixed(sector) < 0.45 && length(away) > 0.30 + 0.35 * mixed(sector + 0.5)) {
            shown = mix(shown, Look < 1.0 ? vec3(0.047, 0.024, 0.039) : Look < 2.0 ? vec3(0.471, 0.031, 0.102) : vec3(0.01, 0.01, 0.01), Lines * World);
        }
        // A bright edge round the two, as wide as a pixel of the effects.
        vec2 step = vec2(max(2.0, size.y / 300.0)) / size;
        bool beside = isFigure(texCoord0 + vec2(step.x, 0.0)) || isFigure(texCoord0 - vec2(step.x, 0.0))
            || isFigure(texCoord0 + vec2(0.0, step.y)) || isFigure(texCoord0 - vec2(0.0, step.y));
        if (beside) {
            shown = mix(edge, shown, Back);
        }
    }
    fragColor = vec4(shown, 1.0);
}
