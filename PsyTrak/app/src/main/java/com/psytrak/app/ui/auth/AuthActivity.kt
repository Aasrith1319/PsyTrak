package com.psytrak.app.ui.auth

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.psytrak.app.R
import com.psytrak.app.databinding.ActivityAuthBinding

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.auth_container, LoginFragment())
                .commit()
        }
    }

    fun navigateTo(fragment: androidx.fragment.app.Fragment, addToBackStack: Boolean = true) {
        val tx = supportFragmentManager.beginTransaction()
            .replace(R.id.auth_container, fragment)
        if (addToBackStack) tx.addToBackStack(null)
        tx.commit()
    }
}
