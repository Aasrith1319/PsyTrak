package com.psytrak.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.psytrak.app.databinding.FragmentRegisterBinding
import com.psytrak.app.ui.dashboard.MainActivity
import com.psytrak.app.viewmodel.AuthViewModel

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: AuthViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[AuthViewModel::class.java]

        binding.btnRegister.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirm = binding.etConfirmPassword.text.toString().trim()
            if (validateInputs(name, email, password, confirm)) {
                viewModel.signUp(email, password, name)
            }
        }

        binding.tvLogin.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        observeAuthState()
    }

    private fun validateInputs(name: String, email: String, password: String, confirm: String): Boolean {
        if (name.isEmpty()) { binding.etName.error = "Name required"; return false }
        if (email.isEmpty()) { binding.etEmail.error = "Email required"; return false }
        if (password.length < 8) { binding.etPassword.error = "Min 8 characters required"; return false }
        val hasDigitOrSpecial = password.any { it.isDigit() } || password.any { !it.isLetterOrDigit() }
        if (!hasDigitOrSpecial) { binding.etPassword.error = "Add a number or special character"; return false }
        if (password != confirm) { binding.etConfirmPassword.error = "Passwords don't match"; return false }
        return true
    }

    private fun observeAuthState() {
        viewModel.authState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is AuthViewModel.AuthState.Loading -> {
                    binding.btnRegister.isEnabled = false
                    binding.progressBar.visibility = View.VISIBLE
                }
                is AuthViewModel.AuthState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    startActivity(Intent(requireActivity(), MainActivity::class.java))
                    requireActivity().finish()
                }
                is AuthViewModel.AuthState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
                else -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnRegister.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
