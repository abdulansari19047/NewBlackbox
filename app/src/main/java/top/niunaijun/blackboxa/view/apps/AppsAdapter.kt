package top.niunaijun.blackboxa.view.apps

import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import cbfg.rvadapter.RVHolder
import cbfg.rvadapter.RVHolderFactory
import top.niunaijun.blackboxa.R
import top.niunaijun.blackboxa.app.AppManager
import top.niunaijun.blackboxa.bean.AppInfo
import top.niunaijun.blackboxa.databinding.ItemAppBinding
import android.util.Log
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.Color
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView



class AppsAdapter(private val userId: Int = 0) : RVHolderFactory() {
    
    companion object {
        private const val TAG = "AppsAdapter"
        private const val MAX_ICON_SIZE = 96 
        private val DEFAULT_ICON_COLOR = Color.parseColor("#CCCCCC")

        // Per-clone icon style colours (preset variants). "original" and
        // "mono" are handled in code; the rest map a style token to a
        // rounded-square background colour drawn behind the original icon.
        private val ICON_STYLE_COLORS = mapOf(
            "red" to Color.parseColor("#E53935"),
            "blue" to Color.parseColor("#1E88E5"),
            "green" to Color.parseColor("#43A047"),
            "purple" to Color.parseColor("#8E24AA"),
            "orange" to Color.parseColor("#FB8C00"),
            "dark" to Color.parseColor("#37474F")
        )

        fun styleColor(style: String): Int? = ICON_STYLE_COLORS[style]
    }

    override fun createViewHolder(parent: ViewGroup?, viewType: Int, item: Any): RVHolder<out Any> {
        return try {
            AppsVH(inflate(R.layout.item_app, parent), userId)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating ViewHolder: ${e.message}")
            
            FallbackAppsVH(inflate(R.layout.item_app, parent), userId)
        }
    }

    class AppsVH(itemView: View, private val userId: Int = 0) : RVHolder<AppInfo>(itemView) {
        val binding = ItemAppBinding.bind(itemView)
        private var currentIcon: Drawable? = null
        private var isAttached = false

        init {
            try {
                
                binding.icon.scaleType = ImageView.ScaleType.CENTER_CROP
                
                
                itemView.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        if (isAttached) {
                            itemView.viewTreeObserver.removeOnPreDrawListener(this)
                        }
                        return true
                    }
                })
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing ViewHolder: ${e.message}")
            }
        }

        override fun setContent(item: AppInfo, isSelected: Boolean, payload: Any?) {
            try {
                
                val style = AppManager.mRemarkSharedPreferences.getString("IconStyle${userId}_${item.packageName}", "original") ?: "original"
                setIconSafely(applyIconStyle(item.icon, style), item.packageName)
                
                
                val baseName = AppManager.mRemarkSharedPreferences.getString("CustomName${userId}_${item.packageName}", null) ?: item.name ?: "Unknown App"
                binding.name.text = if (userId > 0) "$baseName ${userId + 1}" else baseName
                
                
                if (item.isXpModule) {
                    binding.cornerLabel.visibility = View.VISIBLE
                } else {
                    binding.cornerLabel.visibility = View.INVISIBLE
                }
                
                
                isAttached = true
                
            } catch (e: Exception) {
                Log.e(TAG, "Error setting content for ${item.packageName}: ${e.message}")
                setSafeDefaults()
            }
        }

        private fun applyIconStyle(icon: Drawable?, style: String): Drawable? {
            if (icon == null || style == "original") return icon
            return try {
                val size = MAX_ICON_SIZE
                val src = drawableToBitmap(icon, size)
                val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                if (style == "mono") {
                    val paint = Paint()
                    val matrix = ColorMatrix()
                    matrix.setSaturation(0f)
                    paint.colorFilter = ColorMatrixColorFilter(matrix)
                    canvas.drawBitmap(src, 0f, 0f, paint)
                } else {
                    val color = styleColor(style) ?: return icon
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    bgPaint.color = color
                    val radius = size * 0.22f
                    canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, bgPaint)
                    val pad = (size * 0.16f).toInt()
                    val scaled = Bitmap.createScaledBitmap(src, size - pad * 2, size - pad * 2, true)
                    canvas.drawBitmap(scaled, pad.toFloat(), pad.toFloat(), null)
                }
                BitmapDrawable(itemView.resources, out)
            } catch (e: Exception) {
                Log.w(TAG, "Error styling icon: ${e.message}")
                icon
            }
        }

        private fun drawableToBitmap(d: Drawable, size: Int): Bitmap {
            if (d is BitmapDrawable) {
                val bmp = d.bitmap
                if (bmp != null) return bmp
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, size, size)
            d.draw(canvas)
            return bmp
        }

        private fun setIconSafely(icon: Drawable?, packageName: String) {
            try {
                if (icon != null) {
                    
                    val optimizedIcon = optimizeIcon(icon)
                    binding.icon.setImageDrawable(optimizedIcon)
                    currentIcon = optimizedIcon
                } else {
                    
                    binding.icon.setImageDrawable(createDefaultIcon())
                    currentIcon = null
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to set icon for $packageName: ${e.message}")
                binding.icon.setImageDrawable(createDefaultIcon())
                currentIcon = null
            }
        }

        private fun optimizeIcon(icon: Drawable): Drawable {
            return try {
                
                if (icon is BitmapDrawable) {
                    val bitmap = icon.bitmap
                    if (bitmap.width > MAX_ICON_SIZE || bitmap.height > MAX_ICON_SIZE) {
                        
                        val scaledBitmap = Bitmap.createScaledBitmap(
                            bitmap, MAX_ICON_SIZE, MAX_ICON_SIZE, true
                        )
                        BitmapDrawable(itemView.resources, scaledBitmap)
                    } else {
                        icon
                    }
                } else {
                    icon
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error optimizing icon: ${e.message}")
                icon
            }
        }

        private fun createDefaultIcon(): Drawable {
            return try {
                ColorDrawable(DEFAULT_ICON_COLOR)
            } catch (e: Exception) {
                Log.w(TAG, "Error creating default icon: ${e.message}")
                ColorDrawable(Color.GRAY)
            }
        }

        private fun setSafeDefaults() {
            try {
                binding.icon.setImageDrawable(createDefaultIcon())
                binding.name.text = "Unknown App"
                binding.cornerLabel.visibility = View.INVISIBLE
            } catch (e: Exception) {
                Log.e(TAG, "Error setting safe defaults: ${e.message}")
            }
        }
    }

    
    class FallbackAppsVH(itemView: View, private val userId: Int = 0) : RVHolder<AppInfo>(itemView) {
        val binding = ItemAppBinding.bind(itemView)

        override fun setContent(item: AppInfo, isSelected: Boolean, payload: Any?) {
            try {
                
                val style = AppManager.mRemarkSharedPreferences.getString("IconStyle${userId}_${item.packageName}", "original") ?: "original"
                val bgColor = if (style == "mono") Color.LTGRAY else styleColor(style) ?: DEFAULT_ICON_COLOR
                binding.icon.setImageDrawable(ColorDrawable(bgColor))
                val baseName = AppManager.mRemarkSharedPreferences.getString("CustomName${userId}_${item.packageName}", null) ?: item.name ?: "Unknown App"
                binding.name.text = if (userId > 0) "$baseName ${userId + 1}" else baseName
                binding.cornerLabel.visibility = View.INVISIBLE
            } catch (e: Exception) {
                Log.e(TAG, "Error in fallback ViewHolder: ${e.message}")
            }
        }
    }
}