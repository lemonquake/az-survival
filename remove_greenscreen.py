import sys
import os
from PIL import Image

def process_image(img_path, out_path, color_key="green"):
    if not os.path.exists(img_path):
        print(f"Error: {img_path} does not exist!")
        return False
    print(f"Processing {img_path} (key={color_key})...")
    try:
        with Image.open(img_path) as img:
            img = img.convert("RGBA")
            pixels = img.getdata()
            new_pixels = []
            
            for r, g, b, a in pixels:
                if color_key == "green":
                    # Match green: g is significantly higher than r and b
                    if g > r + 35 and g > b + 35 and g > 70:
                        new_pixels.append((0, 0, 0, 0))  # Transparent
                    else:
                        new_pixels.append((r, g, b, a))
                elif color_key == "blue":
                    # Match blue: b is significantly higher than r and g
                    if b > r + 35 and b > g + 35 and b > 70:
                        new_pixels.append((0, 0, 0, 0))  # Transparent
                    else:
                        new_pixels.append((r, g, b, a))
                else:
                    new_pixels.append((r, g, b, a))
            
            img.putdata(new_pixels)
            img.save(out_path, "PNG")
            print(f"Saved successfully to {out_path}")
            return True
    except Exception as e:
        print(f"Exception while processing {img_path}: {e}")
        return False

if __name__ == "__main__":
    if len(sys.argv) < 3:
        print("Usage: python remove_greenscreen.py <input_image> <output_image> [color_key: green/blue]")
        sys.exit(1)
    
    input_img = sys.argv[1]
    output_img = sys.argv[2]
    key = sys.argv[3] if len(sys.argv) > 3 else "green"
    process_image(input_img, output_img, key)
