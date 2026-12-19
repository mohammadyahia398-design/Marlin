# خريطة شريط الأدوات (Procreate) وأمر الترحيل

مرجع طلبه المستخدم؛ لم يُنفَّذ بعد. الجزء الأول الخريطة المرئية، والثاني الأمر كما أُرسل.

## 1) الخريطة المرئية

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                         MARLIN — STUDIO TOOLBAR                              │
├──────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  [GALLERY] [ACTIONS] [ADJUSTMENTS] [SELECTION] [TRANSFORM]                   │
│      │         │          │             │           │                       │
│      ▼         ▼          ▼             ▼           ▼                       │
│   Projects  Document   Pathfinder    Object      Path Editing                │
│             Actions    Blend Tool    Selection   Transform                   │
│                                                                              │
│  [BRUSH]   [SMUDGE]    [ERASER]      [LAYERS]     [COLOR]                    │
│     │         │           │             │            │                      │
│     ▼         ▼           ▼             ▼            ▼                      │
│  Path      Blend       Shape         Layer        Color                      │
│  Drawing   Tool        Builder       Management   Management                 │
│                        Remove                                                  │
│                        Regions                                                 │
│                                                                              │
├──────────────────────────────────────────────────────────────────────────────┤
│                              CANVAS                                           │
│                                                                              │
│                                                                              │
│                                                                              │
│                                                                              │
├──────────────────────────────────────────────────────────────────────────────┤
│ LEFT SIDEBAR                                                                  │
│                                                                              │
│ [SIZE]                                                                       │
│ [OPACITY]                                                                    │
│ [UNDO]                                                                        │
│ [REDO]                                                                        │
│ [EYEDROPPER]                                                                 │
└──────────────────────────────────────────────────────────────────────────────┘
```

## 2) الأمر

MARLIN — PROCREATE TOOLBAR MAPPING

Replace the current Marlin toolbar organization with the exact Procreate top-toolbar structure.

IMPORTANT:
Do not invent new Marlin tools.
Use existing Marlin tools, components, classes and implementations.

TARGET TOOLBAR

GALLERY | ACTIONS | ADJUSTMENTS | SELECTION | TRANSFORM | BRUSH | SMUDGE | ERASER | LAYERS | COLOR

TOOL MAPPING

1. GALLERY
   - Existing project/gallery functionality.

2. ACTIONS
   - Existing document actions and project operations.

3. ADJUSTMENTS
   - Pathfinder.
   - Blend Tool.
   - Existing applicable adjustment operations.

4. SELECTION
   - Existing object selection.
   - Existing path and shape selection functionality.

5. TRANSFORM
   - Existing path-editing tools.
   - Existing object transformation functionality.

6. BRUSH
   - Existing path drawing and creation tools.

7. SMUDGE
   - Inspect the existing Blend Tool.
   - Do not assume it is equivalent to raster smudging.
   - Preserve its actual functionality.

8. ERASER
   - Existing Shape Builder removal operations.
   - Existing subtractive geometry operations.
   - Preserve the original implementations.

9. LAYERS
   - Existing layer management.

10. COLOR
    - Existing color management and palette functionality.

MIGRATION REQUIREMENTS

1. Inspect all existing Marlin tools and source files.
2. Identify their actual names and implementations.
3. Map every existing tool to the appropriate Procreate toolbar position.
4. Reorganize existing components and source files where necessary.
5. Preserve reusable code and dependencies.
6. Reconnect all buttons, panels and actions.
7. Do not duplicate existing implementations.
8. Do not delete existing functionality without verifying its dependencies.
9. Identify tools that have no direct Procreate equivalent.
10. Report missing functionality instead of inventing implementations.

VISUAL REQUIREMENTS

- Follow Procreate's toolbar order and organization.
- Preserve Marlin's dark glass visual identity.
- Maintain phone and tablet responsiveness.
- Keep the canvas as the primary workspace.
- Preserve existing Marlin interaction logic wherever possible.

FINAL OUTPUT

Provide:

- Complete toolbar mapping.
- Existing-to-new component mapping.
- Actual source file paths.
- Files moved and modified.
- Functions preserved.
- Missing or incompatible functionality.
- Build and validation results.

Do not stop at a visual mockup. Complete the actual migration after auditing the existing code.

## 3) ملاحظة الفحص (من الكود الحالي، 0.343)

- Blend: أمر على شكلين محدَّدين (`Editor.canBlend` ثم `BlendDialog`)، لا أداة.
- الممحاة الحالية: ممحاة حرة (`BrushMode.Eraser`)؛ المطلوب: البنّاء بوضع «حذف» (`BuildMode.Delete`).
- الشفافية والسمدج الراستري: لا يوجدان في Marlin ولا يُضافان.
