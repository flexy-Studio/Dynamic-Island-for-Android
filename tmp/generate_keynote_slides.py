import os
import math
import subprocess

OUT_DIR = "docs/images"
FONT_MANROPE = "app/src/main/res/font/manrope.ttf"
FONT_NUNITO = "app/src/main/res/font/nunito.ttf"
FONT_FREDOKA = "app/src/main/res/font/fredoka.ttf"
FONT_RUBIK = "app/src/main/res/font/rubik.ttf"
FONT_MONO = "app/src/main/res/font/jetbrains_mono.ttf"
FONT_BOLD = "DejaVu-Sans-Bold"
FONT_SANS = "DejaVu-Sans"

os.makedirs(OUT_DIR, exist_ok=True)


def run_convert(args):
    subprocess.run(["convert"] + args, check=True)


def draw_centered_text(img_path, cx, cy, text, font, size, color):
    # Uses gravity Center relative to full image dimensions by querying WxH or computing offset via gravity Center
    res = subprocess.run(["identify", "-format", "%w %h", img_path], capture_output=True, text=True, check=True)
    w, h = map(int, res.stdout.strip().split())
    dx = cx - w // 2
    dy = cy - h // 2
    sign_x = f"+{dx}" if dx >= 0 else str(dx)
    sign_y = f"+{dy}" if dy >= 0 else str(dy)
    run_convert([
        img_path, "-gravity", "Center", "-font", font, "-pointsize", str(size),
        "-fill", color, "-annotate", f"{sign_x}{sign_y}", text,
        img_path
    ])


def handset_mvg(cx, cy, color, scale=1.0, angle=-135):
    return f"""
    push graphic-context
    translate {cx},{cy}
    rotate {angle}
    scale {scale},{scale}
    fill {color}
    stroke none
    path "M -9,-2 C -5,-7 5,-7 9,-2 L 10,0 C 10.5,1 9.5,2.5 8.5,2.8 L 5.8,3.2 C 4.8,3.3 3.9,2.5 3.6,1.5 L 3.1,0 C 1.2,-0.8 -1.2,-0.8 -3.1,0 L -3.6,1.5 C -3.9,2.5 -4.8,3.3 -5.8,3.2 L -8.5,2.8 C -9.5,2.5 -10.5,1 -10,0 Z"
    pop graphic-context
    """


def make_backdrop(path, w=1920, h=1080, glows=None):
    cmd = [
        "-size", f"{w}x{h}",
        "radial-gradient:#0F172A-#030408",
    ]
    tmp_base = "/tmp/bg_base.png"
    run_convert(cmd + [tmp_base])

    if glows:
        cur = tmp_base
        for i, (cx, cy, r, color, alpha) in enumerate(glows):
            g_layer = f"/tmp/bg_glow_{i}.png"
            nxt = f"/tmp/bg_step_{i}.png"
            run_convert([
                "-size", f"{w}x{h}", "xc:none",
                "-fill", color,
                "-draw", f"circle {cx},{cy} {cx+r},{cy}",
                "-blur", f"0x{int(r*0.55)}",
                "-channel", "A", "-evaluate", "multiply", str(alpha), "+channel",
                g_layer
            ])
            run_convert([cur, g_layer, "-compose", "Screen", "-composite", nxt])
            cur = nxt

        floor_layer = "/tmp/bg_floor.png"
        run_convert([
            "-size", f"{w}x260", "gradient:rgba(255,255,255,0.03)-rgba(0,0,0,0.65)",
            floor_layer
        ])
        run_convert([cur, floor_layer, "-geometry", f"+0+{h-260}", "-compose", "Over", "-composite", path])
    else:
        run_convert([tmp_base, path])


def build_phone_frame(screen_png, out_png, pw=460, ph=940, bezel=14, radius=56, accent="#38BDF8"):
    sw = pw - bezel * 2
    sh = ph - bezel * 2
    sr = max(radius - 10, 20)

    clipped_screen = "/tmp/clipped_screen.png"
    mask_png = "/tmp/screen_mask.png"
    run_convert([
        "-size", f"{sw}x{sh}", "xc:black",
        "-fill", "white",
        "-draw", f"roundrectangle 0,0 {sw-1},{sh-1} {sr},{sr}",
        mask_png
    ])
    run_convert([
        screen_png, "-resize", f"{sw}x{sh}!",
        mask_png, "-alpha", "off", "-compose", "CopyOpacity", "-composite",
        clipped_screen
    ])

    pad_x = 60
    pad_y = 60
    cw = pw + pad_x * 2
    ch = ph + pad_y * 2

    shadow_png = "/tmp/phone_shadow.png"
    run_convert([
        "-size", f"{cw}x{ch}", "xc:none",
        "-fill", "rgba(0,0,0,0.82)",
        "-draw", f"roundrectangle {pad_x},{pad_y+18} {pad_x+pw},{pad_y+ph+18} {radius},{radius}",
        "-blur", "0x26",
        shadow_png
    ])

    glow_png = "/tmp/phone_rim_glow.png"
    run_convert([
        "-size", f"{cw}x{ch}", "xc:none",
        "-stroke", accent, "-strokewidth", "4", "-fill", "none",
        "-draw", f"roundrectangle {pad_x},{pad_y} {pad_x+pw},{pad_y+ph} {radius},{radius}",
        "-blur", "0x14",
        "-channel", "A", "-evaluate", "multiply", "0.35", "+channel",
        glow_png
    ])

    body_png = "/tmp/phone_body.png"
    mvg = f"""
    fill #2A3140
    roundrectangle {pad_x+pw-2},{pad_y+190} {pad_x+pw+5},{pad_y+295} 3,3
    roundrectangle {pad_x+pw-2},{pad_y+325} {pad_x+pw+5},{pad_y+395} 3,3
    fill #1D222D
    stroke rgba(255,255,255,0.22)
    stroke-width 2
    roundrectangle {pad_x},{pad_y} {pad_x+pw},{pad_y+ph} {radius},{radius}
    stroke none
    fill #050608
    roundrectangle {pad_x+5},{pad_y+5} {pad_x+pw-5},{pad_y+ph-5} {radius-4},{radius-4}
    """
    with open("/tmp/phone_body.mvg", "w") as f:
        f.write(mvg)
    run_convert(["-size", f"{cw}x{ch}", "xc:none", "-draw", "@/tmp/phone_body.mvg", body_png])

    step1 = "/tmp/phone_step1.png"
    step2 = "/tmp/phone_step2.png"
    step3 = "/tmp/phone_step3.png"
    run_convert([shadow_png, glow_png, "-compose", "Over", "-composite", step1])
    run_convert([step1, body_png, "-compose", "Over", "-composite", step2])
    run_convert([step2, clipped_screen, "-geometry", f"+{pad_x+bezel}+{pad_y+bezel}", "-compose", "Over", "-composite", step3])

    cam_cx = pad_x + pw // 2
    cam_cy = pad_y + bezel + 22
    overlay_mvg = f"""
    fill #040507
    stroke rgba(255,255,255,0.14)
    stroke-width 1.2
    circle {cam_cx},{cam_cy} {cam_cx+9},{cam_cy}
    fill #12233F
    stroke none
    circle {cam_cx+2},{cam_cy-1} {cam_cx+5},{cam_cy-1}
    """
    with open("/tmp/cam_overlay.mvg", "w") as f:
        f.write(overlay_mvg)
    run_convert([step3, "-draw", "@/tmp/cam_overlay.mvg", out_png])


def homescreen_glyph_mvg(cx, cy, kind):
    if kind == "chat":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill rgba(255,255,255,0.92)
        roundrectangle -10,-8 10,6 5,5
        polygon -5,5 -9,11 -1,5
        pop graphic-context
        """
    if kind == "music":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill rgba(255,255,255,0.92)
        roundrectangle -9,-3 -5,7 2,2
        roundrectangle -2,-9 2,7 2,2
        roundrectangle 5,-5 9,7 2,2
        pop graphic-context
        """
    if kind == "maps":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill rgba(255,255,255,0.92)
        circle 0,-3 7,-3
        polygon -6,-1 6,-1 0,10
        fill rgba(0,0,0,0.22)
        circle 0,-3 2.8,-3
        pop graphic-context
        """
    if kind == "browser":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill none
        stroke rgba(255,255,255,0.92)
        stroke-width 2.2
        circle 0,0 9,0
        line -9,0 9,0
        ellipse 0,0 4.5,9 0,360
        pop graphic-context
        """
    if kind == "clock":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill none
        stroke rgba(255,255,255,0.92)
        stroke-width 2.2
        circle 0,0 9,0
        polyline 0,-5 0,0 4,3
        pop graphic-context
        """
    if kind == "camera":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill rgba(255,255,255,0.92)
        roundrectangle -10,-6 10,8 3.5,3.5
        roundrectangle -4,-9 4,-5 1.5,1.5
        fill rgba(0,0,0,0.25)
        circle 0,1 4.2,1
        pop graphic-context
        """
    if kind == "gallery":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill rgba(255,255,255,0.92)
        roundrectangle -10,-8 10,8 3,3
        fill rgba(0,0,0,0.26)
        polygon -8,6 -2,-2 3,6
        polygon 0,6 5,0 8,6
        circle 5,-4 2,-4
        pop graphic-context
        """
    if kind == "phone":
        return handset_mvg(cx, cy, "rgba(255,255,255,0.92)", scale=0.95, angle=-135)
    # settings / sliders
    return f"""
    push graphic-context
    translate {cx},{cy}
    stroke rgba(255,255,255,0.92)
    stroke-width 2.2
    line -8,-4 8,-4
    line -8,4 8,4
    fill rgba(255,255,255,0.92)
    stroke none
    circle -3,-4 -0.5,-4
    circle 3,4 5.5,4
    pop graphic-context
    """


def make_android_wallpaper(out_png, sw, sh, c1="#111C38", c2="#070A12", dim=False, show_lockscreen=False, show_homescreen=False, show_map=False):
    run_convert(["-size", f"{sw}x{sh}", f"gradient:{c1}-{c2}", out_png])

    wave = "/tmp/wall_wave.png"
    run_convert([
        "-size", f"{sw}x{sh}", "xc:none",
        "-fill", "#1E3A8A", "-draw", f"ellipse {int(sw*0.2)},{int(sh*0.35)} {int(sw*0.55)},{int(sh*0.30)} 0,360",
        "-fill", "#312E81", "-draw", f"ellipse {int(sw*0.85)},{int(sh*0.65)} {int(sw*0.50)},{int(sh*0.32)} 0,360",
        "-blur", "0x55",
        "-channel", "A", "-evaluate", "multiply", "0.45", "+channel",
        wave
    ])
    run_convert([out_png, wave, "-compose", "Screen", "-composite", out_png])

    if show_map:
        map_mvg = f"""
        fill #0F1722
        rectangle 0,0 {sw},{sh}
        stroke #1B2738
        stroke-width 14
        line 0,{int(sh*0.35)} {sw},{int(sh*0.52)}
        line {int(sw*0.25)},0 {int(sw*0.42)},{sh}
        line 0,{int(sh*0.72)} {sw},{int(sh*0.62)}
        stroke-width 22
        stroke #253449
        line {int(sw*0.55)},0 {int(sw*0.48)},{sh}
        line 0,{int(sh*0.48)} {sw},{int(sh*0.40)}
        stroke #22C55E
        stroke-width 10
        line {int(sw*0.49)},{sh} {int(sw*0.51)},{int(sh*0.44)}
        line {int(sw*0.51)},{int(sh*0.44)} {sw},{int(sh*0.40)}
        fill #38BDF8
        stroke white
        stroke-width 3
        circle {int(sw*0.50)},{int(sh*0.66)} {int(sw*0.50)+14},{int(sh*0.66)}
        """
        with open("/tmp/map.mvg", "w") as f:
            f.write(map_mvg)
        run_convert([out_png, "-draw", "@/tmp/map.mvg", out_png])

    if show_lockscreen:
        ly = sh - 58
        rx = sw - 52
        mvg = f"""
        fill rgba(255,255,255,0.92)
        font {FONT_FREDOKA}
        font-size 104
        text {int(sw*0.22)},{int(sh*0.36)} "12:45"
        fill rgba(255,255,255,0.68)
        font {FONT_NUNITO}
        font-size 21
        text {int(sw*0.28)},{int(sh*0.405)} "Mon, Nov 30"

        fill rgba(255,255,255,0.10)
        stroke rgba(255,255,255,0.16)
        stroke-width 1.2
        circle 52,{ly} 76,{ly}
        circle {rx},{ly} {rx+24},{ly}

        stroke none
        fill rgba(255,255,255,0.86)
        polygon 46,{ly-7} 58,{ly-7} 55,{ly-2} 49,{ly-2}
        roundrectangle 49,{ly-2} 55,{ly+8} 1.5,1.5
        stroke rgba(255,255,255,0.86)
        stroke-width 1.6
        line 47,{ly-10} 57,{ly-10}

        stroke none
        fill rgba(255,255,255,0.86)
        roundrectangle {rx-9},{ly-5} {rx+9},{ly+7} 3,3
        roundrectangle {rx-4},{ly-8} {rx+4},{ly-4} 1.5,1.5
        fill #141C30
        circle {rx},{ly+1} {rx+3.8},{ly+1}

        fill rgba(255,255,255,0.75)
        roundrectangle {int(sw*0.36)},{sh-18} {int(sw*0.64)},{sh-14} 2,2
        """
        with open("/tmp/lock.mvg", "w") as f:
            f.write(mvg)
        run_convert([out_png, "-draw", "@/tmp/lock.mvg", out_png])

    if show_homescreen:
        dock_y = sh - 102
        cols = [int(sw * 0.16), int(sw * 0.385), int(sw * 0.615), int(sw * 0.84)]
        dock_apps = [("#30D158", "phone"), ("#0A84FF", "browser"), ("#FF9F0A", "chat"), ("#BF5AF2", "camera")]
        app_rows = [
            (int(sh * 0.56), [("#2AABEE", "chat"), ("#FF375F", "music"), ("#34D399", "maps"), ("#60A5FA", "browser")]),
            (int(sh * 0.70), [("#F59E0B", "clock"), ("#EC4899", "gallery"), ("#8B5CF6", "settings"), ("#10B981", "camera")]),
        ]
        parts = []
        parts.append(f"fill rgba(255,255,255,0.08)\nstroke rgba(255,255,255,0.10)\nstroke-width 1\nroundrectangle 34,{int(sh*0.46)} {sw-34},{int(sh*0.46)+44} 22,22\nstroke none")
        for ry, row_items in app_rows:
            for cx, (col, kind) in zip(cols, row_items):
                parts.append(f"fill {col}\nroundrectangle {cx-24},{ry-24} {cx+24},{ry+24} 14,14")
                parts.append(homescreen_glyph_mvg(cx, ry, kind))
        parts.append(f"fill rgba(255,255,255,0.08)\nroundrectangle 24,{dock_y-34} {sw-24},{dock_y+34} 28,28")
        for cx, (col, kind) in zip(cols, dock_apps):
            parts.append(f"fill {col}\nroundrectangle {cx-24},{dock_y-24} {cx+24},{dock_y+24} 14,14")
            parts.append(homescreen_glyph_mvg(cx, dock_y, kind))
        parts.append(f"fill rgba(255,255,255,0.75)\nroundrectangle {int(sw*0.36)},{sh-18} {int(sw*0.64)},{sh-14} 2,2")
        with open("/tmp/home.mvg", "w") as f:
            f.write("\n".join(parts))
        run_convert([out_png, "-draw", "@/tmp/home.mvg", out_png])

    sb_mvg = f"""
    fill rgba(255,255,255,0.88)
    font {FONT_BOLD}
    font-size 14
    text 24,28 "12:45"
    font-size 12
    text {sw-96},28 "5G"
    stroke rgba(255,255,255,0.88)
    stroke-width 1.6
    fill none
    roundrectangle {sw-58},17 {sw-26},31 3,3
    fill rgba(255,255,255,0.88)
    stroke none
    roundrectangle {sw-56},19 {sw-32},29 2,2
    """
    with open("/tmp/sb.mvg", "w") as f:
        f.write(sb_mvg)
    run_convert([out_png, "-draw", "@/tmp/sb.mvg", out_png])

    if dim:
        run_convert([out_png, "-fill", "rgba(0,0,0,0.42)", "-draw", f"rectangle 0,0 {sw},{sh}", out_png])


def draw_album_art(out_png, size=64, c1="#FF375F", c2="#5E5CE6"):
    run_convert([
        "-size", f"{size}x{size}", f"gradient:{c1}-{c2}",
        "(", "-size", f"{size}x{size}", "xc:none", "-fill", "#FDE047",
        "-draw", f"circle {int(size*0.7)},{int(size*0.3)} {int(size*0.95)},{int(size*0.3)}",
        "-blur", f"0x{int(size*0.25)}", "-channel", "A", "-evaluate", "multiply", "0.55", "+channel", ")",
        "-compose", "Screen", "-composite",
        out_png
    ])


def draw_rounded_card_bg(w, h, r, bg_color="#000000", border_color=None, border_w=2, out_png="/tmp/card.png"):
    mvg = []
    if border_color:
        mvg.append(f"fill {bg_color}\nstroke {border_color}\nstroke-width {border_w}\nroundrectangle 1,1 {w-2},{h-2} {r},{r}")
    else:
        mvg.append(f"fill {bg_color}\nstroke none\nroundrectangle 0,0 {w-1},{h-1} {r},{r}")
    with open("/tmp/card_bg.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert(["-size", f"{w}x{h}", "xc:none", "-draw", "@/tmp/card_bg.mvg", out_png])


def draw_split_pill_and_bubble(screen_png, sw, sh):
    pw, ph = 248, 48
    bw = 92
    gap = 10
    total_w = pw + gap + bw
    px = (sw - total_w) // 2
    py = 44

    pill = "/tmp/split_pill.png"
    draw_rounded_card_bg(pw, ph, 24, "#000000", "#FF375F", 1.8, pill)
    art = "/tmp/split_art.png"
    draw_album_art(art, 30, "#FF375F", "#7C3AED")
    art_r = "/tmp/split_art_r.png"
    mask = "/tmp/art_mask.png"
    run_convert(["-size", "30x30", "xc:black", "-fill", "white", "-draw", "roundrectangle 0,0 29,29 8,8", mask])
    run_convert([art, mask, "-alpha", "off", "-compose", "CopyOpacity", "-composite", art_r])
    run_convert([pill, art_r, "-geometry", "+10+9", "-compose", "Over", "-composite", pill])

    bars = [10, 18, 24, 14, 20]
    mvg = [
        f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 12.5\ntext 48,22 \"Blinding Lights\"",
        f"fill rgba(255,255,255,0.62)\nfont {FONT_NUNITO}\nfont-size 11\ntext 48,36 \"The Weeknd\""
    ]
    bx = 194
    for h_bar in bars:
        y0 = 24 - h_bar // 2
        y1 = 24 + h_bar // 2
        mvg.append(f"fill #FF375F\nroundrectangle {bx},{y0} {bx+3},{y1} 1.5,1.5")
        bx += 6
    with open("/tmp/split_pill_txt.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert([pill, "-draw", "@/tmp/split_pill_txt.mvg", pill])

    bub = "/tmp/split_bub.png"
    draw_rounded_card_bg(bw, ph, 24, "#000000", "#FF9F0A", 1.8, bub)
    bub_mvg = f"""
    stroke rgba(255,159,10,0.28)
    stroke-width 2.5
    fill none
    circle 21,24 29,24
    stroke #FF9F0A
    arc 13,16 29,32 270,130
    stroke none
    fill #FF9F0A
    font {FONT_FREDOKA}
    font-size 16
    text 37,30 "01:30"
    """
    with open("/tmp/split_bub.mvg", "w") as f:
        f.write(bub_mvg)
    run_convert([bub, "-draw", "@/tmp/split_bub.mvg", bub])

    run_convert([screen_png, pill, "-geometry", f"+{px}+{py}", "-compose", "Over", "-composite", screen_png])
    run_convert([screen_png, bub, "-geometry", f"+{px+pw+gap}+{py}", "-compose", "Over", "-composite", screen_png])


def draw_expanded_media_card(screen_png, sw, sh):
    cw, ch = sw - 32, 224
    cx, cy = 16, 42
    card = "/tmp/exp_media.png"

    art_bg = "/tmp/media_art_bg.png"
    draw_album_art(art_bg, 256, "#FF375F", "#3B82F6")
    run_convert([
        art_bg, "-resize", f"{cw}x{ch}!", "-blur", "0x36",
        "-fill", "rgba(0,0,0,0.52)", "-draw", f"rectangle 0,0 {cw},{ch}",
        card
    ])
    mask = "/tmp/media_mask.png"
    run_convert(["-size", f"{cw}x{ch}", "xc:black", "-fill", "white", "-draw", f"roundrectangle 0,0 {cw-1},{ch-1} 34,34", mask])
    run_convert([card, mask, "-alpha", "off", "-compose", "CopyOpacity", "-composite", card])
    run_convert([
        card, "-fill", "none", "-stroke", "rgba(255,55,95,0.75)", "-strokewidth", "2",
        "-draw", f"roundrectangle 1,1 {cw-2},{ch-2} 34,34",
        card
    ])

    art = "/tmp/media_thumb.png"
    draw_album_art(art, 60, "#FF375F", "#6366F1")
    tmask = "/tmp/tmask.png"
    run_convert(["-size", "60x60", "xc:black", "-fill", "white", "-draw", "roundrectangle 0,0 59,59 14,14", tmask])
    run_convert([art, tmask, "-alpha", "off", "-compose", "CopyOpacity", "-composite", art])
    run_convert([card, art, "-geometry", "+22+28", "-compose", "Over", "-composite", card])

    bars = [10, 18, 24, 15, 21, 12]
    mvg = [
        f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 18\ntext 94,54 \"Blinding Lights\"",
        f"fill rgba(255,255,255,0.76)\nfont {FONT_NUNITO}\nfont-size 14\ntext 94,76 \"The Weeknd • Headphones\""
    ]
    bx = cw - 66
    for h_b in bars:
        mvg.append(f"fill #FFFFFF\nroundrectangle {bx},{58 - h_b//2} {bx+3.5},{58 + h_b//2} 1.8,1.8")
        bx += 7

    wy = 122
    sx0, sx1 = 24, cw - 24
    prog_x = sx0 + int((sx1 - sx0) * 0.42)
    pts = []
    for x in range(sx0, prog_x, 4):
        y = wy + math.sin((x - sx0) * 0.24) * 3.5
        pts.append(f"{x},{y:.1f}")
    mvg.append(f"fill none\nstroke rgba(255,255,255,0.24)\nstroke-width 3.5\nline {prog_x},{wy} {sx1},{wy}")
    mvg.append(f"stroke #FFFFFF\nstroke-width 3.5\npolyline {' '.join(pts)}")
    mvg.append(f"fill #FFFFFF\nstroke none\ncircle {prog_x},{wy} {prog_x+6},{wy}")

    mvg.append(f"fill rgba(255,255,255,0.78)\nfont {FONT_FREDOKA}\nfont-size 12.5\ntext 24,145 \"01:14\"")
    mvg.append(f"text {cw-64},145 \"-2:06\"")

    cy_btn = 180
    mid = cw // 2
    mvg.append(f"fill #FFFFFF\nrectangle {mid-76},{cy_btn-10} {mid-73},{cy_btn+10}\npolygon {mid-72},{cy_btn} {mid-56},{cy_btn-10} {mid-56},{cy_btn+10}")
    mvg.append(f"fill rgba(255,255,255,0.20)\ncircle {mid},{cy_btn} {mid+23},{cy_btn}")
    mvg.append(f"fill #FFFFFF\nroundrectangle {mid-8},{cy_btn-10} {mid-3},{cy_btn+10} 2,2\nroundrectangle {mid+3},{cy_btn-10} {mid+8},{cy_btn+10} 2,2")
    mvg.append(f"fill #FFFFFF\npolygon {mid+56},{cy_btn-10} {mid+56},{cy_btn+10} {mid+72},{cy_btn}\nrectangle {mid+73},{cy_btn-10} {mid+76},{cy_btn+10}")

    hx = cw - 42
    mvg.append(f"fill rgba(255,255,255,0.14)\ncircle {hx},{cy_btn} {hx+17},{cy_btn}")
    mvg.append(f"fill none\nstroke #FFFFFF\nstroke-width 2\narc {hx-8},{cy_btn-7} {hx+8},{cy_btn+7} 180,360")
    mvg.append(f"fill #FFFFFF\nstroke none\nroundrectangle {hx-10},{cy_btn-1} {hx-6},{cy_btn+7} 2,2\nroundrectangle {hx+6},{cy_btn-1} {hx+10},{cy_btn+7} 2,2")

    with open("/tmp/exp_media.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert([card, "-draw", "@/tmp/exp_media.mvg", card])
    run_convert([screen_png, card, "-geometry", f"+{cx}+{cy}", "-compose", "Over", "-composite", screen_png])


def draw_expanded_call_card(screen_png, sw, sh):
    cw, ch = sw - 32, 108
    cx, cy = 16, 42
    card = "/tmp/exp_call.png"
    draw_rounded_card_bg(cw, ch, 34, "#000000", "rgba(48,209,88,0.82)", 2.0, card)

    mvg = f"""
    fill rgba(48,209,88,0.22)
    circle 46,54 71,54
    {handset_mvg(46, 54, "#30D158", scale=1.05, angle=-135)}

    fill rgba(255,255,255,0.68)
    font {FONT_NUNITO}
    font-size 13.5
    text 84,48 "Incoming call"
    fill #FFFFFF
    font {FONT_BOLD}
    font-size 18.5
    text 84,72 "Tania Castillo"

    fill #FF453A
    circle {cw-94},54 {cw-70},54
    {handset_mvg(cw-94, 54, "#FFFFFF", scale=1.05, angle=0)}

    fill #30D158
    circle {cw-38},54 {cw-14},54
    {handset_mvg(cw-38, 54, "#FFFFFF", scale=1.05, angle=-135)}
    """
    with open("/tmp/exp_call.mvg", "w") as f:
        f.write(mvg)
    run_convert([card, "-draw", "@/tmp/exp_call.mvg", card])
    run_convert([screen_png, card, "-geometry", f"+{cx}+{cy}", "-compose", "Over", "-composite", screen_png])


def draw_expanded_notification_card(screen_png, sw, sh):
    cw, ch = sw - 32, 232
    cx, cy = 16, 42
    card = "/tmp/exp_notif.png"
    draw_rounded_card_bg(cw, ch, 32, "#000000", "#0A84FF", 2.0, card)

    mvg = f"""
    fill #2AABEE
    circle 44,50 67,50
    fill #FFFFFF
    polygon 32,49 54,40 48,60 42,53
    fill #CBE9FB
    polygon 42,53 54,40 45,55

    fill #2AABEE
    font {FONT_BOLD}
    font-size 13.5
    text 78,43 "Telegram"
    fill rgba(255,159,10,0.20)
    roundrectangle 152,29 188,47 7,7
    fill #FF9F0A
    font {FONT_BOLD}
    font-size 10.5
    text 160,42 "VIP"
    fill #FFFFFF
    font {FONT_BOLD}
    font-size 19
    text 78,66 "Alexey"
    fill rgba(255,255,255,0.55)
    font {FONT_BOLD}
    font-size 18
    text {cw-40},48 "×"

    fill #2AABEE
    roundrectangle {cw//2 - 22},88 {cw//2 - 2},95 3.5,3.5
    fill rgba(255,255,255,0.28)
    circle {cw//2 + 8},91.5 {cw//2 + 11.5},91.5
    circle {cw//2 + 21},91.5 {cw//2 + 24.5},91.5

    fill rgba(255,255,255,0.90)
    font {FONT_NUNITO}
    font-size 16
    text 24,126 "Are we still meeting at 19:00?"
    text 24,148 "Send the updated APK build!"

    fill #161B26
    stroke rgba(42,171,238,0.55)
    stroke-width 1.4
    roundrectangle 22,172 {cw-120},214 21,21
    stroke none
    fill #8E95A5
    font {FONT_NUNITO}
    font-size 14.5
    text 38,198 "Reply..."

    fill #0A84FF
    circle {cw-88},193 {cw-68},193
    fill #FFFFFF
    polygon {cw-97},192 {cw-80},185 {cw-84},201 {cw-89},195

    fill #161B26
    circle {cw-38},193 {cw-18},193
    fill rgba(255,255,255,0.68)
    font {FONT_BOLD}
    font-size 17
    text {cw-44},199 "×"
    """
    with open("/tmp/exp_notif.mvg", "w") as f:
        f.write(mvg)
    run_convert([card, "-draw", "@/tmp/exp_notif.mvg", card])
    run_convert([screen_png, card, "-geometry", f"+{cx}+{cy}", "-compose", "Over", "-composite", screen_png])


def draw_expanded_navigation_card(screen_png, sw, sh):
    cw, ch = sw - 32, 168
    cx, cy = 16, 42
    card = "/tmp/exp_nav.png"
    draw_rounded_card_bg(cw, ch, 32, "#000000", "#30D158", 2.0, card)

    mvg = f"""
    fill rgba(48,209,88,0.22)
    roundrectangle 22,28 76,82 16,16
    stroke #30D158
    stroke-width 4.5
    fill none
    line 40,70 40,48
    line 40,48 58,48
    fill #30D158
    stroke none
    polygon 55,40 66,48 55,56

    fill #30D158
    font {FONT_BOLD}
    font-size 22
    text 90,50 "250 m"
    fill rgba(255,255,255,0.68)
    font {FONT_NUNITO}
    font-size 13.5
    text 172,49 "• Google Maps"
    fill #FFFFFF
    font {FONT_BOLD}
    font-size 15
    text 90,74 "Turn right on Tverskaya"
    fill #8E95A5
    font {FONT_RUBIK}
    font-size 12.5
    text 90,94 "ETA 12 min • 1.4 km"

    fill #30D158
    roundrectangle 22,114 {cw-136},152 18,18
    fill #161B26
    roundrectangle {cw-124},114 {cw-22},152 18,18
    """
    with open("/tmp/exp_nav.mvg", "w") as f:
        f.write(mvg)
    run_convert([card, "-draw", "@/tmp/exp_nav.mvg", card])
    draw_centered_text(card, (22 + cw - 136) // 2, 133, "Open Maps", FONT_BOLD, 14, "#000000")
    draw_centered_text(card, (cw - 124 + cw - 22) // 2, 133, "Hide", FONT_NUNITO, 14, "rgba(255,255,255,0.82)")
    run_convert([screen_png, card, "-geometry", f"+{cx}+{cy}", "-compose", "Over", "-composite", screen_png])


def all_events_icon_mvg(cx, cy, kind):
    if kind == "media":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill #FFFFFF
        roundrectangle -7,-3 -4,6 1.5,1.5
        roundrectangle -1.5,-7 1.5,6 1.5,1.5
        roundrectangle 4,-4 7,6 1.5,1.5
        pop graphic-context
        """
    if kind == "timer":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill none
        stroke #FFFFFF
        stroke-width 2
        circle 0,1 6.5,1
        line -2,-7 2,-7
        polyline 0,-3 0,1 3,3
        pop graphic-context
        """
    if kind == "nav":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill none
        stroke #FFFFFF
        stroke-width 2.2
        polyline -3,6 -3,-2 4,-2
        fill #FFFFFF
        stroke none
        polygon 2,-6 7,-2 2,2
        pop graphic-context
        """
    if kind == "torch":
        return f"""
        push graphic-context
        translate {cx},{cy}
        fill #FFFFFF
        polygon -5,-6 5,-6 3,-2 -3,-2
        roundrectangle -2.5,-2 2.5,7 1.2,1.2
        pop graphic-context
        """
    return f"""
    push graphic-context
    translate {cx},{cy}
    fill none
    stroke #FFFFFF
    stroke-width 2.2
    line 0,-6 0,4
    polyline -4,0 0,4 4,0
    line -5,7 5,7
    pop graphic-context
    """


def draw_all_events_screen(screen_png, sw, sh):
    run_convert(["-size", f"{sw}x{sh}", "gradient:#06070C-#0C101B", screen_png])
    mvg = [
        f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 21\ntext 24,84 \"Active Events\"",
        f"fill rgba(10,132,255,0.20)\nroundrectangle 184,63 256,88 12,12",
        f"fill #1C2230\ncircle {sw-38},75 {sw-20},75",
    ]
    cards = [
        ("Blinding Lights", "The Weeknd • Playing", "#FF375F", "media", "01:14"),
        ("Timer", "Countdown active", "#FF9F0A", "timer", "01:30"),
        ("Google Maps", "Turn right on Main St", "#30D158", "nav", "250 m"),
        ("Flashlight", "Variable beam active", "#FF9F0A", "torch", "60%"),
        ("Chrome Download", "dynamic-island.apk", "#30D158", "download", "68%"),
    ]
    y = 112
    badges = []
    for title, sub, acc, kind, badge in cards:
        mvg.append(f"fill #121622\nstroke rgba(255,255,255,0.08)\nstroke-width 1.2\nroundrectangle 20,{y} {sw-20},{y+88} 22,22\nstroke none")
        mvg.append(f"fill rgba(255,255,255,0.07)\ncircle 58,{y+44} 78,{y+44}")
        mvg.append(f"fill {acc}\nroundrectangle 44,{y+30} 72,{y+58} 8,8")
        mvg.append(all_events_icon_mvg(58, y + 44, kind))
        mvg.append(f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 16\ntext 92,{y+38} \"{title}\"")
        mvg.append(f"fill #9CA3AF\nfont {FONT_NUNITO}\nfont-size 13\ntext 92,{y+60} \"{sub}\"")
        mvg.append(f"fill #1B2130\nroundrectangle {sw-96},{y+28} {sw-34},{y+58} 12,12")
        badges.append((sw - 65, y + 43, badge, acc))
        y += 102
    mvg.append(f"fill rgba(255,255,255,0.72)\nroundrectangle {int(sw*0.36)},{sh-18} {int(sw*0.64)},{sh-14} 2,2")
    with open("/tmp/all_events.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert([screen_png, "-draw", "@/tmp/all_events.mvg", screen_png])
    draw_centered_text(screen_png, 220, 75, "5 active", FONT_BOLD, 12, "#0A84FF")
    draw_centered_text(screen_png, sw - 38, 75, "×", FONT_BOLD, 16, "rgba(255,255,255,0.78)")
    for bx, by, txt, col in badges:
        draw_centered_text(screen_png, bx, by, txt, FONT_FREDOKA, 14, col)


def draw_torch_plus_customization(screen_png, sw, sh):
    run_convert(["-size", f"{sw}x{sh}", "gradient:#08090D-#0D1017", screen_png])
    mvg = [
        f"fill #121620\nstroke rgba(255,255,255,0.08)\nstroke-width 1.2\nroundrectangle 18,220 {sw-18},360 22,22\nstroke none",
        f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 16\ntext 36,254 \"App Language\"",
        f"fill #9CA3AF\nfont {FONT_NUNITO}\nfont-size 12.5\ntext 36,274 \"Instant bilingual switch across overlay\"",
        f"fill #1A202E\nroundrectangle 36,294 {sw//2-6},338 14,14",
        f"fill rgba(10,132,255,0.22)\nstroke #0A84FF\nstroke-width 1.5\nroundrectangle {sw//2+6},294 {sw-36},338 14,14\nstroke none",

        f"fill #121620\nstroke rgba(255,255,255,0.08)\nstroke-width 1.2\nroundrectangle 18,378 {sw-18},690 22,22\nstroke none",
        f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 16\ntext 36,412 \"Island Geometry\"",
        f"fill rgba(10,132,255,0.20)\nroundrectangle {sw-110},392 {sw-36},422 12,12",

        f"fill #06070A\nroundrectangle 36,434 {sw-36},498 14,14",
        f"fill #000000\nstroke #0A84FF\nstroke-width 1.5\nroundrectangle {sw//2-58},448 {sw//2+58},482 17,17\nstroke none",
    ]

    sliders = [
        ("Pill Width", "124 dp", 0.42, 530),
        ("Springiness", "65%", 0.65, 588),
        ("Outline Width", "1.0 dp", 0.30, 646),
    ]
    for lbl, val, frac, sy in sliders:
        mvg.append(f"fill #E5E7EB\nfont {FONT_NUNITO}\nfont-size 13\ntext 36,{sy} \"{lbl}\"")
        mvg.append(f"fill #0A84FF\nfont {FONT_FREDOKA}\nfont-size 13\ntext {sw-86},{sy} \"{val}\"")
        sx0, sx1 = 36, sw - 36
        kx = int(sx0 + (sx1 - sx0) * frac)
        mvg.append(f"fill rgba(255,255,255,0.12)\nroundrectangle {sx0},{sy+12} {sx1},{sy+18} 3,3")
        mvg.append(f"fill #0A84FF\nroundrectangle {sx0},{sy+12} {kx},{sy+18} 3,3")
        mvg.append(f"fill #FFFFFF\ncircle {kx},{sy+15} {kx+8},{sy+15}")

    mvg.append(f"fill rgba(255,255,255,0.72)\nroundrectangle {int(sw*0.36)},{sh-18} {int(sw*0.64)},{sh-14} 2,2")
    with open("/tmp/custom_bg.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert([screen_png, "-draw", "@/tmp/custom_bg.mvg", screen_png])

    draw_centered_text(screen_png, (36 + sw // 2 - 6) // 2, 316, "Русский", FONT_BOLD, 14, "#9CA3AF")
    draw_centered_text(screen_png, (sw // 2 + 6 + sw - 36) // 2, 316, "English", FONT_BOLD, 14, "#0A84FF")
    draw_centered_text(screen_png, (sw - 110 + sw - 36) // 2, 407, "Center", FONT_BOLD, 12, "#0A84FF")

    cw, ch = sw - 32, 128
    card = "/tmp/exp_torch.png"
    draw_rounded_card_bg(cw, ch, 30, "#000000", "#FF9F0A", 2.0, card)
    bar_x0, bar_x1 = 18, cw - 18
    fill_x = int(bar_x0 + (bar_x1 - bar_x0) * 0.60)
    step_ticks = ""
    for frac in [0.20, 0.40, 0.60, 0.80]:
        tx = int(bar_x0 + (bar_x1 - bar_x0) * frac)
        col = "rgba(0,0,0,0.28)" if tx < fill_x else "rgba(255,255,255,0.22)"
        step_ticks += f"\nfill {col}\ncircle {tx},91 {tx+2.5},91"

    t_mvg = f"""
    fill rgba(255,159,10,0.24)
    circle 36,42 54,42
    fill #FF9F0A
    polygon 30,35 42,35 39.5,39.5 32.5,39.5
    roundrectangle 33,39.5 39,50 1.5,1.5

    font {FONT_BOLD}
    font-size 17
    fill #FFFFFF
    text 66,48 "Torch"
    fill rgba(255,159,10,0.18)
    roundrectangle 126,30 172,54 9,9
    fill #FF9F0A
    roundrectangle {cw-78},26 {cw-18},58 16,16

    fill rgba(255,255,255,0.12)
    roundrectangle {bar_x0},76 {bar_x1},106 15,15
    fill #FF9F0A
    roundrectangle {bar_x0},76 {fill_x},106 15,15
    {step_ticks}
    fill rgba(0,0,0,0.78)
    font {FONT_BOLD}
    font-size 11.5
    text 32,95 "BRIGHTNESS"
    """
    with open("/tmp/exp_torch.mvg", "w") as f:
        f.write(t_mvg)
    run_convert([card, "-draw", "@/tmp/exp_torch.mvg", card])
    draw_centered_text(card, 149, 42, "60%", FONT_FREDOKA, 13.5, "#FF9F0A")
    draw_centered_text(card, cw - 48, 42, "Off", FONT_BOLD, 13.5, "#000000")
    run_convert([screen_png, card, "-geometry", "+16+42", "-compose", "Over", "-composite", screen_png])


def toast_vector_icon(ix, iy, icon_kind, col):
    if icon_kind == "bolt":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill {col}
        polygon 1,-10 -6,1 -1,1 -3,10 6,-1 1,-1
        pop graphic-context
        """
    if icon_kind == "headphones":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill none
        stroke {col}
        stroke-width 2.2
        path "M -7,2 A 7,7 0 0,1 7,2"
        fill {col}
        stroke none
        roundrectangle -9,0 -5,6 2,2
        roundrectangle 5,0 9,6 2,2
        pop graphic-context
        """
    if icon_kind == "shield":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill {col}
        path "M 0,-9 L 8,-6 L 8,1 C 8,6 4,9 0,10 C -4,9 -8,6 -8,1 L -8,-6 Z"
        fill none
        stroke #05070B
        stroke-width 2.2
        polyline -3.5,1 -1,4 4,-2
        pop graphic-context
        """
    if icon_kind == "hotspot":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill {col}
        circle 0,0 2.6,0
        fill none
        stroke {col}
        stroke-width 1.8
        path "M -5,-4 A 6,6 0 0,0 -5,4"
        path "M 5,-4 A 6,6 0 0,1 5,4"
        path "M -8,-7 A 10,10 0 0,0 -8,7"
        path "M 8,-7 A 10,10 0 0,1 8,7"
        pop graphic-context
        """
    if icon_kind == "timer":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill none
        stroke rgba(255,159,10,0.30)
        stroke-width 2.4
        circle 0,1 7.5,1
        stroke {col}
        path "M 0,-6.5 A 7.5,7.5 0 1,1 -6.5,5"
        line -2.5,-9 2.5,-9
        stroke-width 2
        polyline 0,-3 0,1 3,3
        pop graphic-context
        """
    if icon_kind == "alarm":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill none
        stroke {col}
        stroke-width 2
        circle 0,1 7.2,1
        line -7.5,-6 -4.5,-8.5
        line 4.5,-8.5 7.5,-6
        polyline 0,-3 0,1 3,3
        pop graphic-context
        """
    if icon_kind == "download":
        return f"""
        push graphic-context
        translate {ix},{iy}
        fill none
        stroke rgba(48,209,88,0.28)
        stroke-width 2.2
        circle 0,0 8.5,0
        stroke {col}
        path "M 0,-8.5 A 8.5,8.5 0 1,1 -7.5,4"
        stroke-width 2
        line 0,-4.5 0,3.5
        polyline -3,0.5 0,3.5 3,0.5
        pop graphic-context
        """
    return ""


def draw_toast_pill(out_png, w, h, border_col, icon_kind, left_col, right_label, right_col):
    draw_rounded_card_bg(w, h, h // 2, "#05070B", border_col, 2.0, out_png)
    mvg = []
    if icon_kind == "privacy":
        mvg.append(f"fill #FF9F0A\ncircle 30,{h//2} 37,{h//2}")
        mvg.append(f"fill #30D158\ncircle 50,{h//2} 57,{h//2}")
        mvg.append(f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size 17\ntext 72,{h//2+6} \"{right_label}\"")
    else:
        mvg.append(f"fill rgba(255,255,255,0.08)\ncircle 32,{h//2} 47,{h//2}")
        mvg.append(toast_vector_icon(32, h // 2, icon_kind, left_col))
        mvg.append(f"fill {right_col}\nfont {FONT_FREDOKA}\nfont-size 18\ntext 62,{h//2+6} \"{right_label}\"")
    with open("/tmp/toast_pill.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert([out_png, "-draw", "@/tmp/toast_pill.mvg", out_png])


def add_keynote_typography(img_path, title_lines, subtitle_lines, x=110, y=380, title_size=74):
    mvg = []
    cy = y
    for line in title_lines:
        mvg.append(f"fill #FFFFFF\nfont {FONT_BOLD}\nfont-size {title_size}\ntext {x},{cy} \"{line}\"")
        cy += int(title_size * 1.14)
    cy += 14
    for sline in subtitle_lines:
        mvg.append(f"fill #94A3B8\nfont {FONT_NUNITO}\nfont-size 30\ntext {x},{cy} \"{sline}\"")
        cy += 40
    with open("/tmp/keynote_txt.mvg", "w") as f:
        f.write("\n".join(mvg))
    run_convert([img_path, "-draw", "@/tmp/keynote_txt.mvg", img_path])


def render_slide_1():
    bg = "/tmp/s1_bg.png"
    make_backdrop(bg, glows=[
        (1340, 480, 440, "#0A84FF", 0.34),
        (1460, 320, 280, "#FF375F", 0.25),
    ])
    sw, sh = 432, 912
    scr = "/tmp/s1_scr.png"
    make_android_wallpaper(scr, sw, sh, c1="#132043", c2="#070A12", show_lockscreen=True)
    draw_split_pill_and_bubble(scr, sw, sh)
    phone = "/tmp/s1_phone.png"
    build_phone_frame(scr, phone, pw=460, ph=940, bezel=14, radius=56, accent="#38BDF8")

    mvg = f"""
    fill rgba(10,132,255,0.16)
    stroke rgba(56,189,248,0.45)
    stroke-width 1.4
    roundrectangle 110,275 415,315 20,20
    stroke none
    fill #38BDF8
    font {FONT_BOLD}
    font-size 15
    text 134,300 "ANDROID  •  JETPACK COMPOSE"
    """
    with open("/tmp/s1_badge.mvg", "w") as f:
        f.write(mvg)
    run_convert([bg, "-draw", "@/tmp/s1_badge.mvg", bg])
    add_keynote_typography(
        bg,
        ["Dynamic Island"],
        ["Live Activities, Split Mode &", "fluid spring physics for Android"],
        x=110, y=410
    )
    run_convert([bg, phone, "-geometry", "+1080+15", "-compose", "Over", "-composite", "-quality", "92", f"{OUT_DIR}/slide_1_hero_island.jpg"])


def render_slide_2():
    bg = "/tmp/s2_bg.png"
    make_backdrop(bg, glows=[
        (690, 560, 380, "#FF375F", 0.28),
        (1250, 560, 380, "#30D158", 0.26),
    ])
    add_keynote_typography(
        bg,
        ["Media & Calls"],
        ["Live equalizer, wavy scrubber & instant call controls"],
        x=100, y=115
    )

    sw, sh = 382, 792
    scr_l = "/tmp/s2_scr_l.png"
    make_android_wallpaper(scr_l, sw, sh, dim=True, show_homescreen=True)
    draw_expanded_media_card(scr_l, sw, sh)
    phone_l = "/tmp/s2_phone_l.png"
    build_phone_frame(scr_l, phone_l, pw=410, ph=820, bezel=14, radius=52, accent="#FF375F")

    scr_r = "/tmp/s2_scr_r.png"
    make_android_wallpaper(scr_r, sw, sh, dim=True, show_homescreen=True)
    draw_expanded_call_card(scr_r, sw, sh)
    phone_r = "/tmp/s2_phone_r.png"
    build_phone_frame(scr_r, phone_r, pw=410, ph=820, bezel=14, radius=52, accent="#30D158")

    tmp = "/tmp/s2_tmp.png"
    run_convert([bg, phone_l, "-geometry", "+440+190", "-compose", "Over", "-composite", tmp])
    run_convert([tmp, phone_r, "-geometry", "+970+190", "-compose", "Over", "-composite", "-quality", "92", f"{OUT_DIR}/slide_2_media_calls.jpg"])


def render_slide_3():
    bg = "/tmp/s3_bg.png"
    make_backdrop(bg, glows=[
        (1310, 420, 460, "#2AABEE", 0.34),
    ])
    add_keynote_typography(
        bg,
        ["Smart Stack &", "Inline Reply"],
        ["Swipe stacked notifications vertically", "and reply without leaving your app"],
        x=110, y=380
    )

    sw, sh = 432, 912
    scr = "/tmp/s3_scr.png"
    make_android_wallpaper(scr, sw, sh, c1="#0F2038", c2="#06080E", dim=True, show_homescreen=True)
    draw_expanded_notification_card(scr, sw, sh)
    phone = "/tmp/s3_phone.png"
    build_phone_frame(scr, phone, pw=460, ph=940, bezel=14, radius=56, accent="#2AABEE")

    run_convert([bg, phone, "-geometry", "+1080+15", "-compose", "Over", "-composite", "-quality", "92", f"{OUT_DIR}/slide_3_notifications_stack.jpg"])


def render_slide_4():
    bg = "/tmp/s4_bg.png"
    make_backdrop(bg, glows=[
        (1260, 520, 460, "#30D158", 0.28),
        (920, 360, 260, "#0A84FF", 0.24),
    ])
    add_keynote_typography(
        bg,
        ["30+ Live", "Indicators"],
        ["Turn-by-turn navigation &", "kinetic system capsules"],
        x=95, y=380
    )

    sw, sh = 392, 812
    scr = "/tmp/s4_scr.png"
    make_android_wallpaper(scr, sw, sh, show_map=True)
    draw_expanded_navigation_card(scr, sw, sh)
    phone = "/tmp/s4_phone.png"
    build_phone_frame(scr, phone, pw=420, ph=840, bezel=14, radius=52, accent="#30D158")

    cur = "/tmp/s4_cur.png"
    run_convert([bg, phone, "-geometry", "+1040+60", "-compose", "Over", "-composite", cur])

    pills = [
        (715, 190, 270, 56, "#30D158", "bolt", "#30D158", "Charging  82%", "#FFFFFF"),
        (695, 310, 290, 56, "#0A84FF", "headphones", "#38BDF8", "Headphones 80%", "#FFFFFF"),
        (715, 430, 270, 56, "#30D158", "shield", "#30D158", "VPN Active", "#30D158"),
        (705, 550, 280, 56, "#0284C7", "hotspot", "#38BDF8", "Hotspot On", "#38BDF8"),
        (1585, 220, 260, 56, "#FF9F0A", "timer", "#FF9F0A", "Timer  01:30", "#FF9F0A"),
        (1585, 340, 260, 56, "#5E5CE6", "alarm", "#818CF8", "Alarm  07:30", "#818CF8"),
        (1585, 460, 260, 56, "#30D158", "download", "#30D158", "Download 68%", "#FFFFFF"),
        (1585, 580, 260, 56, "#FF9F0A", "privacy", "#FF9F0A", "Mic & Camera", "#FFFFFF"),
    ]
    for idx, (px, py, w, h, bc, ik, lc, rl, rc) in enumerate(pills):
        p_png = f"/tmp/s4_pill_{idx}.png"
        draw_toast_pill(p_png, w, h, bc, ik, lc, rl, rc)
        nxt = f"/tmp/s4_step_{idx}.png"
        run_convert([cur, p_png, "-geometry", f"+{px}+{py}", "-compose", "Over", "-composite", nxt])
        cur = nxt

    run_convert([cur, "-quality", "92", f"{OUT_DIR}/slide_4_system_kinetics.jpg"])


def render_slide_5():
    bg = "/tmp/s5_bg.png"
    make_backdrop(bg, glows=[
        (700, 560, 380, "#FF9F0A", 0.25),
        (1280, 560, 380, "#0A84FF", 0.28),
    ])
    add_keynote_typography(
        bg,
        ["Expanded Controls & Calibration"],
        ["All Events switcher, Torch dimmer & pixel-accurate geometry"],
        x=100, y=108, title_size=62
    )

    sw, sh = 382, 792
    scr_l = "/tmp/s5_scr_l.png"
    draw_all_events_screen(scr_l, sw, sh)
    phone_l = "/tmp/s5_phone_l.png"
    build_phone_frame(scr_l, phone_l, pw=410, ph=820, bezel=14, radius=52, accent="#0A84FF")

    scr_r = "/tmp/s5_scr_r.png"
    draw_torch_plus_customization(scr_r, sw, sh)
    phone_r = "/tmp/s5_phone_r.png"
    build_phone_frame(scr_r, phone_r, pw=410, ph=820, bezel=14, radius=52, accent="#FF9F0A")

    tmp = "/tmp/s5_tmp.png"
    run_convert([bg, phone_l, "-geometry", "+440+190", "-compose", "Over", "-composite", tmp])
    run_convert([tmp, phone_r, "-geometry", "+970+190", "-compose", "Over", "-composite", "-quality", "92", f"{OUT_DIR}/slide_5_customization_lab.jpg"])


if __name__ == "__main__":
    render_slide_1()
    render_slide_2()
    render_slide_3()
    render_slide_4()
    render_slide_5()
    print("All 5 slides rendered successfully.")
