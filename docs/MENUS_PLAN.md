# خطة القوائم الأربع الرئيسية (مرجع Procreate)

الخطة كما أرسلها المستخدم، بلا تعديل. لم تُنفَّذ بعد.

```
MARLIN — FOUR MAIN MENU SYSTEMS
Architecture Reference: Procreate
Purpose: Replace Procreate tools with Marlin tools
==================================================

MARLIN EDITOR
│
├── 01. ACTIONS (إجراءات المشروع)
│   │
│   ├── ADD
│   │   ├── Add Shape
│   │   ├── Add Rectangle
│   │   ├── Add Ellipse
│   │   ├── Add Polygon
│   │   ├── Add Star
│   │   ├── Add Custom Shape
│   │   ├── Add Text
│   │   ├── Add Image
│   │   ├── Add Vector Asset
│   │   └── Import SVG
│   │
│   ├── CANVAS
│   │   ├── Canvas Size
│   │   ├── Canvas Background
│   │   ├── Artboard Settings
│   │   ├── Grid Settings
│   │   ├── Guides
│   │   ├── Snapping Settings
│   │   └── Drawing Area
│   │
│   ├── SHARE / EXPORT
│   │   ├── Export SVG
│   │   ├── Export PNG
│   │   ├── Export PDF
│   │   ├── Export JPEG
│   │   ├── Export Selected Objects
│   │   ├── Export Artboard
│   │   └── Export Project
│   │
│   ├── VIDEO
│   │   ├── Design History
│   │   ├── Operation History
│   │   └── Export Preview
│   │
│   ├── PREFERENCES
│   │   ├── Interface Settings
│   │   ├── Canvas Settings
│   │   ├── Grid & Guides
│   │   ├── Snapping
│   │   ├── Units (DP / PX)
│   │   ├── Touch Settings
│   │   ├── Stylus Settings
│   │   └── Shortcuts
│   │
│   └── HELP
│       ├── Tool Guide
│       ├── Keyboard / Touch Guide
│       └── About Marlin
│
├── 02. ADJUSTMENTS (التعديلات والمؤثرات)
│   │
│   ├── GEOMETRY
│   │   ├── Offset Path
│   │   ├── Expand Path
│   │   ├── Contract Path
│   │   ├── Simplify Path
│   │   ├── Round Corners
│   │   ├── Smooth Path
│   │   └── Outline Stroke
│   │
│   ├── SHAPE OPERATIONS
│   │   ├── Union
│   │   ├── Subtract
│   │   ├── Intersect
│   │   ├── Exclude
│   │   ├── Divide
│   │   └── Merge Shapes
│   │
│   ├── PATH EFFECTS
│   │   ├── Warp
│   │   ├── Bend
│   │   ├── Twist
│   │   ├── Zigzag
│   │   ├── Wave
│   │   ├── Distort
│   │   └── Transform Effect
│   │
│   ├── APPEARANCE
│   │   ├── Fill
│   │   ├── Stroke
│   │   ├── Stroke Width
│   │   ├── Stroke Alignment
│   │   ├── Opacity
│   │   ├── Gradient
│   │   └── Blend Modes
│   │
│   └── EFFECTS
│       ├── Blur
│       ├── Shadow
│       ├── Inner Shadow
│       ├── Glow
│       ├── Bevel
│       ├── Noise
│       └── Custom Effects
│
├── 03. SELECTION (التحديد)
│   │
│   ├── SELECTION MODES
│   │   ├── Object Selection
│   │   ├── Direct Selection
│   │   ├── Node Selection
│   │   ├── Path Selection
│   │   ├── Multi Selection
│   │   └── Group Selection
│   │
│   ├── SELECTION METHODS
│   │   ├── Tap to Select
│   │   ├── Freehand Selection
│   │   ├── Rectangle Selection
│   │   ├── Ellipse Selection
│   │   ├── Lasso Selection
│   │   └── Select by Color
│   │
│   ├── SELECTION OPERATIONS
│   │   ├── Add to Selection
│   │   ├── Remove from Selection
│   │   ├── Invert Selection
│   │   ├── Select All
│   │   ├── Deselect
│   │   ├── Duplicate Selection
│   │   └── Group Selection
│   │
│   └── SELECTION OPTIONS
│       ├── Select Similar
│       ├── Select Same Fill
│       ├── Select Same Stroke
│       ├── Lock Selection
│       └── Hide Selection
│
└── 04. TRANSFORM (التحويل الهندسي)
    │
    ├── TRANSFORM MODES
    │   ├── Free Transform
    │   ├── Uniform Transform
    │   ├── Distort
    │   ├── Perspective
    │   ├── Warp
    │   ├── Mesh Transform
    │   └── Node Transform
    │
    ├── POSITION
    │   ├── Move
    │   ├── X / Y Coordinates
    │   ├── Align Left
    │   ├── Align Center
    │   ├── Align Right
    │   ├── Align Top
    │   ├── Align Middle
    │   └── Align Bottom
    │
    ├── SIZE
    │   ├── Width
    │   ├── Height
    │   ├── Lock Aspect Ratio
    │   └── Scale
    │
    ├── ROTATION
    │   ├── Rotate Free
    │   ├── Rotate 90°
    │   ├── Rotate 180°
    │   ├── Flip Horizontal
    │   └── Flip Vertical
    │
    ├── DISTRIBUTION
    │   ├── Distribute Horizontally
    │   ├── Distribute Vertically
    │   ├── Equal Spacing
    │   └── Smart Alignment
    │
    └── ADVANCED
        ├── Transform Origin
        ├── Pivot Point
        ├── Duplicate Transform
        ├── Repeat Transform
        └── Reset Transform

==================================================
GLOBAL RULES
==================================================

1. Preserve the four-menu architecture and navigation concept.
2. Replace Procreate-specific drawing functions with Marlin
   vector-design functions.
3. Do not copy Procreate's internal implementation.
4. Reuse existing Marlin tools and engines whenever available.
5. Do not create duplicate tools or duplicate engines.
6. Every menu must support contextual availability:
   unavailable operations should be disabled.
7. Support phone and tablet layouts.
8. Preserve Marlin's existing visual design system.
9. No Material or Material3 components.
10. Inspect existing source code before implementing anything.
11. Map every proposed tool to its existing Marlin implementation.
12. Do not modify the protected Marlin repository without
    explicit authorization.

END OF ARCHITECTURE
```
